package com.nova.aiassistant.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.aiassistant.NovaApp
import com.nova.aiassistant.actions.ActionExecutor
import com.nova.aiassistant.ai.AiClient
import com.nova.aiassistant.ai.WebSearchHelper
import com.nova.aiassistant.data.ActionResultBadge
import com.nova.aiassistant.data.AppSettings
import com.nova.aiassistant.data.AssistantStatus
import com.nova.aiassistant.data.ChatMessage
import com.nova.aiassistant.data.MemoryFact
import com.nova.aiassistant.data.MessageRole
import com.nova.aiassistant.data.NovaNote
import com.nova.aiassistant.voice.VoiceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class NovaUiState(
    val messages: List<ChatMessage> = emptyList(),
    val notes: List<NovaNote> = emptyList(),
    val memories: List<MemoryFact> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val status: AssistantStatus = AssistantStatus.READY,
    val inputText: String = "",
    val partialVoiceText: String = "",
    val isListening: Boolean = false,
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val toastMessage: String? = null,
    val testStatus: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NovaApp
    private val prefs = app.preferences
    private val db = app.database
    private val aiClient = AiClient()
    private val webSearchHelper = WebSearchHelper()
    private val actionExecutor = ActionExecutor(application, db)

    private val _uiState = MutableStateFlow(NovaUiState())
    val uiState: StateFlow<NovaUiState> = _uiState.asStateFlow()

    private val voiceManager: VoiceManager = VoiceManager(
        context = application,
        onSpeechResult = { text ->
            _uiState.update { it.copy(partialVoiceText = "", inputText = text) }
            sendMessage(text, fromVoice = true)
        },
        onSpeechPartial = { partial ->
            // Show live caption only — wait for final speech so full sentence is understood accurately
            _uiState.update { it.copy(partialVoiceText = partial) }
        },
        onListeningChanged = { listening ->
            _uiState.update {
                it.copy(
                    isListening = listening,
                    partialVoiceText = if (listening) it.partialVoiceText else "",
                    status = computeStatus(listening, it.isThinking, it.isSpeaking, it.settings.apiKey)
                )
            }
        },
        onSpeakingChanged = { speaking ->
            _uiState.update {
                it.copy(
                    isSpeaking = speaking,
                    status = computeStatus(it.isListening, it.isThinking, speaking, it.settings.apiKey)
                )
            }
        },
        onError = { err ->
            _uiState.update { it.copy(toastMessage = err) }
        }
    )

    init {
        val loadedSettings = prefs.loadSettings()
        voiceManager.setLocale(loadedSettings.voiceLocale)
        val messages = db.getAllMessages()
        val notes = db.getAllNotes()
        val memories = db.getAllMemories()
        _uiState.value = NovaUiState(
            messages = messages,
            notes = notes,
            memories = memories,
            settings = loadedSettings,
            status = computeStatus(false, false, false, loadedSettings.apiKey)
        )
    }

    private fun computeStatus(
        listening: Boolean,
        thinking: Boolean,
        speaking: Boolean,
        apiKey: String
    ): AssistantStatus = when {
        listening -> AssistantStatus.LISTENING
        thinking -> AssistantStatus.THINKING
        speaking -> AssistantStatus.SPEAKING
        apiKey.isBlank() -> AssistantStatus.READY_ONLINE
        else -> AssistantStatus.READY
    }

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun toggleVoiceInput() {
        if (_uiState.value.isListening) {
            voiceManager.stopListening()
        } else {
            voiceManager.startListening(_uiState.value.settings.voiceLocale)
        }
    }

    fun speakMessage(text: String) {
        voiceManager.speak(text)
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun sendMessage(rawText: String = _uiState.value.inputText, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty() || _uiState.value.isThinking) return

        val userMsg = ChatMessage(role = MessageRole.USER, text = text)
        val userId = db.insertMessage(userMsg)
        val savedUserMsg = userMsg.copy(id = userId)

        _uiState.update {
            it.copy(
                messages = it.messages + savedUserMsg,
                inputText = "",
                isThinking = true,
                status = AssistantStatus.THINKING
            )
        }

        // If user has no API key yet: run direct phone commands, smart built-in replies, OR free live web search!
        val settings = _uiState.value.settings
        if (settings.apiKey.isBlank()) {
            val offlineResult = actionExecutor.tryOfflineCommand(text)
            if (offlineResult != null) {
                refreshLocalLists()
                appendAssistantMessage(offlineResult.first, offlineResult.second, fromVoice)
                return
            }

            val instantReply = tryInstantSmartReply(text, settings.userName)
            if (instantReply != null) {
                appendAssistantMessage(instantReply, ActionResultBadge("My Laddoo", "Instant Reply", true), fromVoice)
                return
            }

            viewModelScope.launch {
                val webAnswer = webSearchHelper.lookup(text)
                if (webAnswer != null) {
                    appendAssistantMessage(
                        text = "${webAnswer.title}:\n\n${webAnswer.summary}",
                        badge = ActionResultBadge("Online • ${webAnswer.source}", "Live Answer", true),
                        speakIfEnabled = fromVoice
                    )
                } else {
                    // NEVER auto-open Google without being asked! Reply politely right inside chat.
                    appendAssistantMessage(
                        text = "Maine samjha: \"$text\" — lekin iska exact jawab abhi mujhe nahi mila.\n\n" +
                            "• Agar Google pe kholna ho toh bolo: **\"Google pe $text search karo\"**\n" +
                            "• Ya **Settings** mein apni free **Gemini / Groq API key** daal do, phir main har baat bilkul insaan ki tarah samajh kar jawab dunga!",
                        badge = ActionResultBadge("Chat Reply", "No auto-redirect", true),
                        speakIfEnabled = fromVoice
                    )
                }
            }
            return
        }

        val currentHistory = _uiState.value.messages
        val memories = _uiState.value.memories

        viewModelScope.launch {
            val result = aiClient.generateReply(
                settings = settings,
                history = currentHistory,
                memories = memories,
                userMessage = text
            )

            result.onSuccess { rawReply ->
                val parsed = actionExecutor.parseAiOutput(rawReply)
                val badge = parsed.actionJson?.let { actionJson ->
                    val b = actionExecutor.execute(actionJson)
                    refreshLocalLists()
                    b
                }
                val displayText = parsed.cleanText.ifBlank {
                    badge?.detail ?: "Done!"
                }
                appendAssistantMessage(displayText, badge, settings.autoSpeak || fromVoice)
            }.onFailure { err ->
                // Fallback to offline command OR free live web lookup if network/API failed
                val offlineResult = actionExecutor.tryOfflineCommand(text)
                if (offlineResult != null) {
                    refreshLocalLists()
                    appendAssistantMessage(offlineResult.first, offlineResult.second, fromVoice)
                } else {
                    val webAnswer = webSearchHelper.lookup(text)
                    if (webAnswer != null) {
                        appendAssistantMessage(
                            text = "${webAnswer.title}:\n\n${webAnswer.summary}",
                            badge = ActionResultBadge("Online • ${webAnswer.source}", "Live Web Answer", true),
                            speakIfEnabled = fromVoice
                        )
                    } else {
                        appendAssistantMessage(
                            text = err.message ?: "Kuch gadbad ho gayi. Dobara try karo.",
                            badge = ActionResultBadge("Error", "Check API key / internet", false),
                            speakIfEnabled = false
                        )
                    }
                }
            }
        }
    }

    private fun appendAssistantMessage(
        text: String,
        badge: ActionResultBadge?,
        speakIfEnabled: Boolean
    ) {
        val msg = ChatMessage(
            role = MessageRole.ASSISTANT,
            text = text,
            actionBadge = badge
        )
        val id = db.insertMessage(msg)
        val saved = msg.copy(id = id)

        _uiState.update {
            it.copy(
                messages = it.messages + saved,
                isThinking = false,
                status = computeStatus(it.isListening, false, it.isSpeaking, it.settings.apiKey)
            )
        }
        if (speakIfEnabled) {
            voiceManager.speak(text)
        }
    }

    fun executeQuickAction(type: String, payload: Map<String, Any> = emptyMap()) {
        val json = JSONObject().put("type", type)
        payload.forEach { (k, v) -> json.put(k, v) }
        val badge = actionExecutor.execute(json)
        refreshLocalLists()
        _uiState.update { it.copy(toastMessage = "${badge.label}: ${badge.detail}") }
    }

    fun clearChat() {
        db.clearMessages()
        voiceManager.stopSpeaking()
        _uiState.update { it.copy(messages = emptyList(), toastMessage = "Chat cleared") }
    }

    // ---- Notes ----
    fun addNote(title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        db.insertNote(title.ifBlank { content.take(28) }, content.ifBlank { title })
        refreshLocalLists()
    }

    fun toggleNote(note: NovaNote) {
        db.toggleNoteDone(note.id, !note.isDone)
        refreshLocalLists()
    }

    fun deleteNote(id: Long) {
        db.deleteNote(id)
        refreshLocalLists()
    }

    // ---- Memory ----
    fun addMemory(fact: String) {
        if (fact.isBlank()) return
        db.insertMemory(fact)
        refreshLocalLists()
    }

    fun deleteMemory(id: Long) {
        db.deleteMemory(id)
        refreshLocalLists()
    }

    // ---- Settings ----
    fun saveSettings(newSettings: AppSettings) {
        prefs.saveSettings(newSettings)
        voiceManager.setLocale(newSettings.voiceLocale)
        _uiState.update {
            it.copy(
                settings = newSettings,
                toastMessage = "Settings saved!",
                status = computeStatus(it.isListening, it.isThinking, it.isSpeaking, newSettings.apiKey)
            )
        }
    }

    fun testConnection(settings: AppSettings) {
        _uiState.update { it.copy(testStatus = "Testing connection...") }
        viewModelScope.launch {
            val res = aiClient.testConnection(settings)
            _uiState.update {
                it.copy(
                    testStatus = res.fold(
                        onSuccess = { reply -> "Connected! (${reply.take(30)})" },
                        onFailure = { e -> "Failed: ${e.message}" }
                    )
                )
            }
        }
    }

    private fun tryInstantSmartReply(raw: String, userName: String): String? {
        val lower = raw.trim().lowercase(java.util.Locale.getDefault())
        val namePart = if (userName.isNotBlank()) " $userName" else ""
        return when {
            lower in listOf("hi", "hello", "hey", "namaste", "hlo", "hii", "helo") ->
                "Namaste$namePart! Main My Laddoo hoon. Batao kya help chahiye?"
            lower.contains("kaise ho") || lower.contains("kaisa hai") || lower.contains("how are you") ->
                "Main bilkul mast hoon$namePart! Tum sunao, aaj kya kaam karna hai?"
            lower.contains("tumhara naam") || lower.contains("who are you") || lower.contains("kaun ho") ->
                "Main My Laddoo hoon — tumhara personal AI assistant!"
            lower.contains("time kya") || lower == "time" || lower.contains("kitne baje") -> {
                val t = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                "Abhi time hua hai **$t**."
            }
            lower.contains("date kya") || lower.contains("aaj ki date") || lower.contains("kaun sa din") || lower == "date" -> {
                val d = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                "Aaj **$d** hai."
            }
            lower.contains("thanks") || lower.contains("thank you") || lower.contains("shukriya") ->
                "Koi baat nahi$namePart! Hamesha tumhari help ke liye ready hoon."
            lower.contains("bye") || lower.contains("good night") || lower.contains("so raha") || lower.contains("so rahi") ->
                "Bye$namePart! Achhi neend lo, kal milte hain fresh energy ke saath."
            lower.contains("good morning") || lower.contains("suprabhat") ->
                "Good morning$namePart! Aaj ka din shandar ho — pehle paani piyo aur apna target set karo!"
            lower.contains("motivat") || lower.contains("haar") || lower.contains("tired") || lower.contains("thak") ->
                "Thoda rest le lo$namePart, phir wapas shuru karo. Chhoti-chhoti daily mehnat hi bade sapne poora karti hai — main tumhare saath hoon!"
            lower.startsWith("remember ") || lower.startsWith("yaad rakhna ") || lower.startsWith("yaad rakh ") -> {
                val fact = raw.replace(Regex("(?i)^(remember|yaad rakhna|yaad rakh)\\s+(that|ki)?\\s*"), "").trim()
                if (fact.isNotBlank()) {
                    db.insertMemory(fact)
                    refreshLocalLists()
                    "Memory mein save kar diya: \"$fact\""
                } else null
            }
            lower.contains("skin") || lower.contains("irritat") || lower.contains("redness") || lower.contains("itch") ->
                "Sensitive Skin Barrier Care (not medical diagnosis):\n1) Naye actives/fragranced products pause karo.\n2) Lukewarm water se gentle cleanser use karo.\n3) Simple fragrance-free barrier moisturizer lagao.\n4) Naya product hamesha patch test karo. Agar redness/itching badhe toh dermatologist se milo."
            lower.contains("nightly") || lower.contains("evening review") || lower.contains("aaj ka review") -> {
                val hp = app.getSharedPreferences("laddoo_health_prefs", android.content.Context.MODE_PRIVATE)
                val ep = app.getSharedPreferences("laddoo_exam_prefs", android.content.Context.MODE_PRIVATE)
                "Nightly Review:\n• Study Streak: ${ep.getInt("streak", 0)} din\n• Study Timer Today: ${ep.getInt("pomo_minutes_today", 0)} min\n• Steps: ${hp.getInt("steps_today", 0)}\n• Water: ${hp.getInt("water_glasses", 0)}/8 glasses\n• Memories saved: ${_uiState.value.memories.size}"
            }
            lower.contains("ssc") || lower.contains("upsc") || lower.contains("study plan") || lower.contains("padhai") ->
                "SSC CGL 2027 (ASO CSS) Smart 4-Hour Plan:\n• 90m Quantitative Aptitude (Concept → Practice → PYQs)\n• 65m English Comprehension (Vocab + Reading + PYQs)\n• 40m Reasoning (Timed speed drill)\n• 30m General Awareness & Newspaper\n• 15m Typing Practice (27+ WPM)\n\nExams tab mein Pomodoro Timer, Flashcards & Mock Sprint ready hai!"
            lower.matches(Regex("""^\s*-?\d+(\.\d+)?\s*[+\-*/x]\s*-?\d+(\.\d+)?\s*$""")) -> {
                val m = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/x])\s*(-?\d+(?:\.\d+)?)\s*$""").find(lower)
                if (m != null) {
                    val a = m.groupValues[1].toDoubleOrNull() ?: return null
                    val op = m.groupValues[2]
                    val b = m.groupValues[3].toDoubleOrNull() ?: return null
                    val res = when (op) {
                        "+" -> a + b
                        "-" -> a - b
                        "*", "x" -> a * b
                        "/" -> if (b != 0.0) a / b else return "Zero se divide nahi kar sakte!"
                        else -> return null
                    }
                    val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else String.format(java.util.Locale.getDefault(), "%.2f", res)
                    "Jawab hai: **$formatted**"
                } else null
            }
            else -> null
        }
    }

    fun playMorningBrief() {
        val prefsExam = app.getSharedPreferences("laddoo_exam_prefs", android.content.Context.MODE_PRIVATE)
        val prefsHealth = app.getSharedPreferences("laddoo_health_prefs", android.content.Context.MODE_PRIVATE)
        val name = _uiState.value.settings.userName.ifBlank { "Dost" }
        val streak = prefsExam.getInt("streak", 0)
        val exam = prefsExam.getString("target_exam", "SSC CGL") ?: "SSC CGL"
        val steps = prefsHealth.getInt("steps_today", 0)
        val water = prefsHealth.getInt("water_glasses", 0)
        val dateStr = java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(java.util.Date())
        val timeStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())

        val brief = "Namaste $name! Aaj $dateStr hai aur abhi $timeStr hue hain. " +
            "Tumhara target $exam hai aur study streak $streak din ki hai. " +
            "Aaj ke steps $steps hain aur paani $water glass hua hai. " +
            "Consistency hi jeet ki chaabi hai — aaj apna best do!"

        appendAssistantMessage(
            text = brief,
            badge = ActionResultBadge("Morning Brief", "Audio Ready", true),
            speakIfEnabled = true
        )
    }

    fun solvePhotoDoubt(bitmap: android.graphics.Bitmap) {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 78, stream)
        val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)

        val userMsg = ChatMessage(role = MessageRole.USER, text = "📷 Photo doubt bheja — step by step solve karo!")
        val userId = db.insertMessage(userMsg)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg.copy(id = userId),
                isThinking = true,
                status = AssistantStatus.THINKING
            )
        }

        val settings = _uiState.value.settings
        viewModelScope.launch {
            val res = aiClient.solveImageWithGemini(
                settings = settings,
                jpegBase64 = base64,
                prompt = "Solve this exam question or explain this image clearly step-by-step in simple Hinglish."
            )
            res.onSuccess { answer ->
                appendAssistantMessage(
                    text = answer,
                    badge = ActionResultBadge("Photo Solved", "Gemini Vision", true),
                    speakIfEnabled = settings.autoSpeak
                )
            }.onFailure { err ->
                appendAssistantMessage(
                    text = err.message ?: "Photo solve karne ke liye Settings mein free Google Gemini API key daalo.",
                    badge = ActionResultBadge("Vision Key Needed", "Settings -> Gemini", false),
                    speakIfEnabled = false
                )
            }
        }
    }

    private fun refreshLocalLists() {
        _uiState.update {
            it.copy(
                notes = db.getAllNotes(),
                memories = db.getAllMemories()
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
