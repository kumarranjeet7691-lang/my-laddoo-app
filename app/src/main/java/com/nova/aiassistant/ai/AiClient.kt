package com.nova.aiassistant.ai

import com.nova.aiassistant.data.AiMode
import com.nova.aiassistant.data.AiProvider
import com.nova.aiassistant.data.AppSettings
import com.nova.aiassistant.data.ChatMessage
import com.nova.aiassistant.data.MemoryFact
import com.nova.aiassistant.data.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class AiClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateReply(
        settings: AppSettings,
        history: List<ChatMessage>,
        memories: List<MemoryFact>,
        userMessage: String,
        mode: AiMode = AiMode.SMART,
        webContext: WebAnswer? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = settings.apiKey.trim()
            require(apiKey.isNotEmpty()) {
                "API key set nahi hai. Settings tab mein apni ${settings.provider.displayName} API key daalo."
            }

            // FIX ROOT CAUSE: never duplicate the current userMessage if it is already at the tail of history!
            val cleanHistory = history
                .filter { it.role != MessageRole.SYSTEM && it.text.isNotBlank() }
                .let { list ->
                    if (list.isNotEmpty() && list.last().role == MessageRole.USER && list.last().text.trim() == userMessage.trim()) {
                        list.dropLast(1)
                    } else list
                }
                .takeLast(14)

            val systemPrompt = buildSystemPrompt(settings, memories, mode, webContext)
            val temp = when (mode) {
                AiMode.THINKING -> 0.25
                AiMode.DEEP_RESEARCH -> 0.35
                AiMode.WEB_SEARCH -> 0.3
                AiMode.SMART -> 0.65
            }
            val maxTokens = when (mode) {
                AiMode.DEEP_RESEARCH, AiMode.THINKING -> 1800
                else -> 1024
            }

            executeWithRetry {
                when (settings.provider) {
                    AiProvider.GEMINI -> callGemini(settings, systemPrompt, cleanHistory, userMessage, temp, maxTokens)
                    AiProvider.DEEPSEEK, AiProvider.QWEN, AiProvider.GROQ, AiProvider.OPENROUTER, AiProvider.OPENAI ->
                        callOpenAiCompatible(settings, systemPrompt, cleanHistory, userMessage, temp, maxTokens)
                }
            }
        }
    }

    private suspend fun <T> executeWithRetry(block: () -> T): T {
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            try {
                return block()
            } catch (e: IOException) {
                lastError = e
                if (attempt == 0) delay(900)
            } catch (e: IllegalStateException) {
                val msg = e.message.orEmpty()
                val transient = msg.contains("429") || msg.contains("502") || msg.contains("503") || msg.contains("504")
                lastError = e
                if (transient && attempt == 0) delay(1200) else throw e
            }
        }
        throw lastError ?: IllegalStateException("Request failed.")
    }

    suspend fun testConnection(settings: AppSettings): Result<String> =
        generateReply(
            settings = settings,
            history = emptyList(),
            memories = emptyList(),
            userMessage = "Reply with only: Connected OK",
            mode = AiMode.SMART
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
            val url = "$base/v1beta/models/$model:generateContent"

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
                .addHeader("x-goog-api-key", apiKey)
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

    private fun buildSystemPrompt(
        settings: AppSettings,
        memories: List<MemoryFact>,
        mode: AiMode,
        webContext: WebAnswer?
    ): String {
        val now = SimpleDateFormat("EEEE, d MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val memoryBlock = if (memories.isEmpty()) {
            "No saved personal memories yet."
        } else {
            memories.joinToString("\n") { "- ${it.fact}" }
        }
        val nameLine = if (settings.userName.isNotBlank()) "The user's name is ${settings.userName}." else ""

        val modeDirective = when (mode) {
            AiMode.SMART -> "Mode: SMART. Answer directly, naturally, and concisely in the user's language (Hindi/English/Hinglish)."
            AiMode.THINKING -> "Mode: THINKING. Think carefully and verify the result internally. Do not reveal private chain-of-thought; provide a concise conclusion with useful steps, calculations, assumptions, and checks."
            AiMode.WEB_SEARCH -> "Mode: WEB SEARCH. Ground factual claims strictly in the retrieved web context below. Clearly distinguish retrieved facts from your explanation. Never invent URLs."
            AiMode.DEEP_RESEARCH -> "Mode: DEEP RESEARCH. Break the question into structured sections: Summary, Key Findings, Analysis/Comparison, Caveats/Limitations, and Next Steps. The app may provide only one quick-lookup source today; disclose that limitation and never describe a single-source answer as comprehensive multi-source research. Cite only provided sources."
        }

        val webBlock = if (webContext != null) {
            """
            Retrieved Live Web Context (retrieved ${webContext.retrievedAt}):
            - Source: ${webContext.source}
            - Title: ${webContext.title}
            - URL: ${webContext.url}
            - Summary: ${webContext.summary}
            """.trimIndent()
        } else {
            "No external web context retrieved for this message."
        }

        return """
            You are My Laddoo, an independent, intelligent personal AI assistant living on the user's Android phone.
            $modeDirective
            Core safety & honesty rules:
            - Primary exam awareness: SSC CGL 2027 (ASO in CSS).
            - Sensitive skin safety: prioritize gentle, fragrance-free barrier protection, patch testing, and dermatologist advice when persistent. Never diagnose or prescribe.
            - Never fabricate health records, completed tasks, citations, or official previous-year exam questions.
            - Preserve conversation context across follow-up questions (e.g., pronouns like "iska", "usko", "that").
            - Current date and time: $now.
            $nameLine
            Personal style instructions: ${settings.customInstructions}

            Known facts about the user (personal memory):
            $memoryBlock

            $webBlock

            IMPORTANT PHONE ACTION SYSTEM:
            When the user genuinely asks to perform a device action, reply naturally AND append one action tag on a new line:
            [[ACTION:{"type":"...","...":"..."}]]
            Supported types:
            - {"type":"torch","state":"on"|"off"}
            - {"type":"open_app","app":"youtube"}
            - {"type":"dial","number":"9876543210"}
            - {"type":"sms","number":"9876543210","message":"Hello"}
            - {"type":"whatsapp","number":"919876543210","message":"Hi"}
            - {"type":"alarm","hour":7,"minute":30,"label":"Wakeup"}
            - {"type":"timer","seconds":300,"label":"Timer"}
            - {"type":"search","query":"..."}
            - {"type":"open_url","url":"https://..."}
            - {"type":"maps","query":"..."}
            - {"type":"volume","level":"up"|"down"|"mute"|"max"}
            - {"type":"add_note","title":"...","content":"..."}
            - {"type":"remember","fact":"..."}
            Only include [[ACTION:...]] when explicitly requested. Never wrap it in code blocks.
        """.trimIndent()
    }

    private fun callGemini(
        settings: AppSettings,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        maxTokens: Int
    ): String {
        val base = settings.baseUrl.trimEnd('/')
        val model = settings.model.trim().ifEmpty { AiProvider.GEMINI.defaultModel }
        val url = "$base/v1beta/models/$model:generateContent"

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
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", temperature)
                put("maxOutputTokens", maxTokens)
            })
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", settings.apiKey.trim())
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(bodyStr).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP ${response.code}")
                throw IllegalStateException("Gemini error (${response.code}): $errMsg")
            }

            val json = JSONObject(bodyStr)
            val text = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            if (text.isBlank()) throw IllegalStateException("Gemini response blank tha.")
            return text.trim()
        }
    }

    private fun callOpenAiCompatible(
        settings: AppSettings,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        maxTokens: Int
    ): String {
        val base = settings.baseUrl.trimEnd('/')
        val model = settings.model.trim().ifEmpty { settings.provider.defaultModel }
        val url = "$base/chat/completions"

        val messages = JSONArray().put(JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        })
        for (msg in history) {
            val role = if (msg.role == MessageRole.USER) "user" else "assistant"
            messages.put(JSONObject().apply {
                put("role", role)
                put("content", msg.text)
            })
        }
        messages.put(JSONObject().apply {
            put("role", "user")
            put("content", userMessage)
        })

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
        if (settings.provider == AiProvider.OPENROUTER) {
            reqBuilder.addHeader("HTTP-Referer", "https://github.com/kumarranjeet7691-lang/my-laddoo-app")
            reqBuilder.addHeader("X-Title", "My Laddoo")
        }
        val request = reqBuilder
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(bodyStr).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP ${response.code}")
                throw IllegalStateException("${settings.provider.displayName} error (${response.code}): $errMsg")
            }

            val text = JSONObject(bodyStr)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (text.isBlank()) throw IllegalStateException("API response blank tha.")
            return text.trim()
        }
    }
}
