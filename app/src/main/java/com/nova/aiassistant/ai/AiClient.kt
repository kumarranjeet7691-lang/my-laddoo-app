package com.nova.aiassistant.ai

import com.nova.aiassistant.data.AiProvider
import com.nova.aiassistant.data.AppSettings
import com.nova.aiassistant.data.ChatMessage
import com.nova.aiassistant.data.MemoryFact
import com.nova.aiassistant.data.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class AiClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateReply(
        settings: AppSettings,
        history: List<ChatMessage>,
        memories: List<MemoryFact>,
        userMessage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = settings.apiKey.trim()
            require(apiKey.isNotEmpty()) {
                "API key set nahi hai. Settings tab mein apni ${settings.provider.displayName} API key daalo."
            }

            val systemPrompt = buildSystemPrompt(settings, memories)
            val recentHistory = history
                .filter { it.role != MessageRole.SYSTEM }
                .takeLast(14)

            when (settings.provider) {
                AiProvider.GEMINI -> callGemini(settings, systemPrompt, recentHistory, userMessage)
                AiProvider.DEEPSEEK, AiProvider.QWEN, AiProvider.GROQ, AiProvider.OPENAI ->
                    callOpenAiCompatible(settings, systemPrompt, recentHistory, userMessage)
            }
        }
    }

    suspend fun testConnection(settings: AppSettings): Result<String> =
        generateReply(
            settings = settings,
            history = emptyList(),
            memories = emptyList(),
            userMessage = "Reply with only: Connected OK"
        )

    suspend fun solveImageWithGemini(
        settings: AppSettings,
        jpegBase64: String,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = settings.apiKey.trim()
            require(apiKey.isNotEmpty() && settings.provider == AiProvider.GEMINI) {
                "Photo Doubt Solver ke liye Settings mein Google Gemini API key daalo (free hai!)."
            }
            val base = settings.baseUrl.trimEnd('/')
            val model = settings.model.trim().ifEmpty { AiProvider.GEMINI.defaultModel }
            val url = "$base/v1beta/models/$model:generateContent?key=$apiKey"

            val parts = JSONArray()
                .put(JSONObject().put("text", prompt))
                .put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", jpegBase64)
                    )
                )

            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            }

            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(bodyStr).getJSONObject("error").getString("message")
                    }.getOrDefault("HTTP ${resp.code}")
                    throw IllegalStateException("Vision error: $errMsg")
                }
                val text = JSONObject(bodyStr)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) throw IllegalStateException("Photo se jawab nahi mila.")
                text.trim()
            }
        }
    }

    private fun buildSystemPrompt(settings: AppSettings, memories: List<MemoryFact>): String {
        val now = SimpleDateFormat("EEEE, d MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val memoryBlock = if (memories.isEmpty()) {
            "No saved personal memories yet."
        } else {
            memories.joinToString("\n") { "- ${it.fact}" }
        }
        val nameLine = if (settings.userName.isNotBlank()) {
            "The user's name is ${settings.userName}."
        } else {
            ""
        }

        return """
            You are My Laddoo, an independent autonomous personal AI agent & life operating system on the user's Android phone.
            Core goals & rules:
            - Primary exam target awareness: SSC CGL 2027 (ASO in CSS). Give structured, realistic study plans (Concept -> Lecture -> Practice -> PYQs -> Revision).
            - Sensitive skin safety: prioritize gentle, fragrance-free barrier protection, patch testing, and advise seeing a dermatologist if symptoms persist. Never diagnose or prescribe medications.
            - Never fabricate health records, completed tasks, or previous-year exam questions.
            Current date and time: $now.
            $nameLine
            Personal style instructions: ${settings.customInstructions}

            Known facts about the user (personal memory):
            $memoryBlock

            IMPORTANT PHONE ACTION SYSTEM:
            When the user asks you to perform a device action, reply briefly and naturally, AND append exactly one action tag on a new line using this exact format:
            [[ACTION:{"type":"...","...":"..."}]]

            Supported action JSON schemas:
            - Torch on/off: {"type":"torch","state":"on"} or {"type":"torch","state":"off"}
            - Open installed app: {"type":"open_app","app":"youtube"}
            - Open dialer / call number: {"type":"dial","number":"9876543210"}
            - Send SMS: {"type":"sms","number":"9876543210","message":"Hello"}
            - Send WhatsApp message: {"type":"whatsapp","number":"919876543210","message":"Hi"}
            - Set alarm: {"type":"alarm","hour":7,"minute":30,"label":"Morning Wakeup"} (24-hour format)
            - Set timer: {"type":"timer","seconds":300,"label":"Tea timer"}
            - Web search: {"type":"search","query":"weather in Delhi"}
            - Open URL: {"type":"open_url","url":"https://example.com"}
            - Open Maps navigation: {"type":"maps","query":"nearest hospital"}
            - Volume control: {"type":"volume","level":"up"} or "down" or "mute" or "max"
            - Save a note/todo: {"type":"add_note","title":"Grocery","content":"Milk, bread, eggs"}
            - Remember a personal fact: {"type":"remember","fact":"User loves dark coffee"}

            Only include [[ACTION:...]] when the user genuinely wants that device action executed.
            Do not wrap the [[ACTION:...]] tag in markdown code blocks.
        """.trimIndent()
    }

    private fun callGemini(
        settings: AppSettings,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String
    ): String {
        val base = settings.baseUrl.trimEnd('/')
        val model = settings.model.trim().ifEmpty { AiProvider.GEMINI.defaultModel }
        val url = "$base/v1beta/models/$model:generateContent?key=${settings.apiKey.trim()}"

        val contents = JSONArray()
        for (msg in history) {
            val role = if (msg.role == MessageRole.USER) "user" else "model"
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 1024)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(bodyStr).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP ${response.code}")
                throw IllegalStateException("Gemini error: $errMsg")
            }

            val json = JSONObject(bodyStr)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini se koi response nahi aaya.")
            val first = candidates.optJSONObject(0)
                ?: throw IllegalStateException("Empty response from Gemini.")
            val parts = first.optJSONObject("content")?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text").orEmpty()
            if (text.isBlank()) throw IllegalStateException("Gemini response blank tha.")
            return text.trim()
        }
    }

    private fun callOpenAiCompatible(
        settings: AppSettings,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String
    ): String {
        val base = settings.baseUrl.trimEnd('/')
        val model = settings.model.trim().ifEmpty { settings.provider.defaultModel }
        val url = "$base/chat/completions"

        val messages = JSONArray()
        messages.put(
            JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
            }
        )
        for (msg in history) {
            val role = if (msg.role == MessageRole.USER) "user" else "assistant"
            messages.put(
                JSONObject().apply {
                    put("role", role)
                    put("content", msg.text)
                }
            )
        }
        messages.put(
            JSONObject().apply {
                put("role", "user")
                put("content", userMessage)
            }
        )

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.7)
            put("max_tokens", 1024)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(bodyStr).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP ${response.code}")
                throw IllegalStateException("${settings.provider.displayName} error: $errMsg")
            }

            val json = JSONObject(bodyStr)
            val choices = json.optJSONArray("choices")
                ?: throw IllegalStateException("API se koi response nahi aaya.")
            val text = choices.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (text.isBlank()) throw IllegalStateException("API response blank tha.")
            return text.trim()
        }
    }
}
