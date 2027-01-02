package com.nova.aiassistant.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.aiassistant.NovaApp
import com.nova.aiassistant.actions.ActionExecutor
import com.nova.aiassistant.actions.ActionIntentPolicy
import com.nova.aiassistant.ai.AiClient
import com.nova.aiassistant.ai.OfflineStudyCoach
import com.nova.aiassistant.ai.OfflineMathSolver
import com.nova.aiassistant.ai.WebAnswer
import com.nova.aiassistant.ai.WebSearchHelper
import com.nova.aiassistant.data.ActionResultBadge
import com.nova.aiassistant.data.AiMode
import com.nova.aiassistant.data.AppSettings
import com.nova.aiassistant.data.AssistantStatus
import com.nova.aiassistant.data.ChatMessage
import com.nova.aiassistant.data.MemoryFact
import com.nova.aiassistant.data.MessageRole
import com.nova.aiassistant.data.NovaNote
import com.nova.aiassistant.voice.VoiceManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

data class PendingAttachment(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val base64Image: String? = null,
    val extractedText: String? = null
)

data class NovaUiState(
    val messages: List<ChatMessage> = emptyList(),
    val notes: List<NovaNote> = emptyList(),
    val memories: List<MemoryFact> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val aiMode: AiMode = AiMode.SMART,
    val status: AssistantStatus = AssistantStatus.READY,
    val inputText: String = "",
    val partialVoiceText: String = "",
    val pendingAttachment: PendingAttachment? = null,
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

    // Request-ID & Job cancellation guarantee: stale/cancelled responses can NEVER overwrite newer responses!
    private val requestCounter = AtomicLong(0L)
    private var activeGenerationJob: Job? = null

    private val voiceManager: VoiceManager = VoiceManager(
        context = application,
        onSpeechResult = { text ->
            _uiState.update { it.copy(partialVoiceText = "", inputText = text) }
            sendMessage(text, fromVoice = true)
        },
        onSpeechPartial = { partial ->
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

    fun setAiMode(mode: AiMode) {
        _uiState.update { it.copy(aiMode = mode, toastMessage = "Mode: ${mode.label}") }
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

    fun stopGeneration() {
        requestCounter.incrementAndGet() // invalidate any in-flight response
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        voiceManager.stopSpeaking()
        _uiState.update {
            it.copy(
                isThinking = false,
                status = computeStatus(it.isListening, false, it.isSpeaking, it.settings.apiKey),
                toastMessage = "Generation stopped"
            )
        }
    }

    fun deleteMessage(id: Long) {
        db.deleteMessage(id)
        _uiState.update { it.copy(messages = it.messages.filterNot { m -> m.id == id }) }
    }

    fun regenerateLastResponse() {
        val lastUser = _uiState.value.messages.lastOrNull { it.role == MessageRole.USER } ?: return
        stopGeneration()
        val lastMsg = _uiState.value.messages.lastOrNull()
        if (lastMsg != null && lastMsg.role == MessageRole.ASSISTANT) {
            deleteMessage(lastMsg.id)
        }
        sendMessage(lastUser.text, fromVoice = false, skipSavingUser = true)
    }

    fun sendMessage(
        rawText: String = _uiState.value.inputText,
        fromVoice: Boolean = false,
        skipSavingUser: Boolean = false
    ) {
        val attachment = _uiState.value.pendingAttachment
        val typedText = rawText.trim()
        if (typedText.isEmpty() && attachment == null) return

        // Handle attached photo or document first
        if (attachment != null && !skipSavingUser) {
            _uiState.update { it.copy(pendingAttachment = null, inputText = "") }
            if (attachment.isImage && attachment.base64Image != null) {
                val prompt = typedText.ifBlank {
                    "Is photo/screenshot ko dhyan se dekho aur step-by-step simple Hinglish me samjhao ya solve karo."
                }
                sendAttachedImage(attachment, prompt, fromVoice)
                return
            }
            if (!attachment.isImage) {
                val docText = attachment.extractedText.orEmpty()
                if (docText.isBlank()) {
                    _uiState.update {
                        it.copy(toastMessage = "Is file (${attachment.name}) se text read nahi ho paya.")
                    }
                    return
                }
                val prompt = typedText.ifBlank {
                    "Is file ka clear summary, key points aur important details simple Hinglish me batao."
                }
                val combined = "$prompt\n\n[Attached File: ${attachment.name}]\n$docText"
                sendMessageInternal(
                    displayText = "📎 ${attachment.name}\n$prompt",
                    apiText = combined,
                    fromVoice = fromVoice,
                    skipSavingUser = false
                )
                return
            }
        }

        sendMessageInternal(
            displayText = typedText,
            apiText = typedText,
            fromVoice = fromVoice,
            skipSavingUser = skipSavingUser
        )
    }

    private fun sendMessageInternal(
        displayText: String,
        apiText: String,
        fromVoice: Boolean,
        skipSavingUser: Boolean
    ) {
        val text = apiText.trim()
        if (text.isEmpty()) return

        // Cancel any previous in-flight request cleanly and assign a new monotonic requestId
        activeGenerationJob?.cancel()
        val requestId = requestCounter.incrementAndGet()

        val historySnapshot = _uiState.value.messages
        val mode = _uiState.value.aiMode
        val settings = _uiState.value.settings
        val memories = _uiState.value.memories

        if (!skipSavingUser) {
            val userMsg = ChatMessage(role = MessageRole.USER, text = displayText, aiMode = mode.label)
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
        } else {
            _uiState.update { it.copy(isThinking = true, status = AssistantStatus.THINKING) }
        }

        // 1. Check direct phone device commands first
        val deviceAction = actionExecutor.tryOfflineCommand(text)
        if (deviceAction != null && settings.apiKey.isBlank()) {
            refreshLocalLists()
            appendAssistantMessage(
                requestId = requestId,
                text = deviceAction.first,
                badge = deviceAction.second,
                speakIfEnabled = fromVoice,
                aiMode = mode.label
            )
            return
        }

        // 2. No API key configured: honest local handling (NO garbage Wikipedia search for greetings!)
        if (settings.apiKey.isBlank()) {
            val localSmart = tryLocalConversationalOrUtility(text, settings.userName)
            if (localSmart != null) {
                appendAssistantMessage(
                    requestId = requestId,
                    text = localSmart,
                    badge = ActionResultBadge("My Laddoo", mode.label, true),
                    speakIfEnabled = fromVoice,
                    aiMode = mode.label
                )
                return
            }

            activeGenerationJob = viewModelScope.launch {
                val forceWeb = mode == AiMode.WEB_SEARCH || mode == AiMode.DEEP_RESEARCH
                val webAnswer: WebAnswer? = if (forceWeb || webSearchHelper.isSearchWorthy(text)) {
                    webSearchHelper.lookup(text, forceSearch = forceWeb)
                } else null

                if (requestId != requestCounter.get()) return@launch // stale guard

                if (webAnswer != null) {
                    val replyText = if (mode == AiMode.DEEP_RESEARCH) {
                        "## Research Summary: ${webAnswer.title}\n\n${webAnswer.summary}\n\n**Source:** ${webAnswer.source}\n**Retrieved:** ${webAnswer.retrievedAt}\n\n*Note: Single-source summary shown (no AI API key configured). Add a Gemini/DeepSeek/Qwen key in Settings for multi-step AI analysis.*"
                    } else {
                        "${webAnswer.title}\n\n${webAnswer.summary}"
                    }
                    appendAssistantMessage(
                        requestId = requestId,
                        text = replyText,
                        badge = ActionResultBadge(webAnswer.source, "Retrieved ${webAnswer.retrievedAt}", true),
                        speakIfEnabled = fromVoice,
                        sourceName = webAnswer.source,
                        sourceUrl = webAnswer.url,
                        aiMode = mode.label
                    )
                } else {
                    appendAssistantMessage(
                        requestId = requestId,
                        text = "Maine tumhara message samjha: \"$text\".\n\nFull AI conversation ke liye Settings > Provider mein apni free-tier provider API key add karo.\n\nAbhi bina key ke offline commands, notes, basic study guidance aur supported local tools use kar sakte ho. Latest information ke liye Web Search mode ek online lookup try karega.",
                        badge = ActionResultBadge("No API Key", "Settings → Provider", false),
                        speakIfEnabled = fromVoice,
                        aiMode = mode.label
                    )
                }
            }
            return
        }

        // 3. Full Cloud LLM Mode (DeepSeek / Qwen / Gemini / Groq / OpenAI) with real AI Mode behavior!
        activeGenerationJob = viewModelScope.launch {
            val shouldFetchWeb = mode == AiMode.WEB_SEARCH || mode == AiMode.DEEP_RESEARCH ||
                (mode == AiMode.SMART && webSearchHelper.isSearchWorthy(text) && looksCurrentOrFactual(text))

            val webContext = if (shouldFetchWeb) {
                webSearchHelper.lookup(text, forceSearch = mode == AiMode.WEB_SEARCH || mode == AiMode.DEEP_RESEARCH)
            } else null

            if (requestId != requestCounter.get()) return@launch

            val result = aiClient.generateReply(
                settings = settings,
                history = historySnapshot,
                memories = memories,
                userMessage = text,
                mode = mode,
                webContext = webContext
            )

            if (requestId != requestCounter.get()) return@launch // stale guard

            result.onSuccess { rawReply ->
                val parsed = actionExecutor.parseAiOutput(rawReply)
                val requestedAction = parsed.actionJson
                val actionAllowed = requestedAction?.let {
                    ActionIntentPolicy.isExplicitlyRequested(it.optString("type"), text)
                } == true

                val badge = when {
                    requestedAction != null && !actionAllowed ->
                        ActionResultBadge("Action Not Executed", "No matching explicit command in your message", false)
                    actionAllowed -> {
                        val actionResult = actionExecutor.execute(requestedAction!!)
                        refreshLocalLists()
                        actionResult
                    }
                    webContext != null ->
                        ActionResultBadge("${settings.provider.displayName} • ${webContext.source}", mode.label, true)
                    else -> ActionResultBadge(settings.provider.displayName, mode.label, true)
                }

                val displayText = parsed.cleanText.ifBlank {
                    if (requestedAction != null && !actionAllowed) {
                        "Maine phone action perform nahi kiya, kyunki tumhare message mein us action ki clear request nahi thi."
                    } else {
                        badge.detail
                    }
                }
                appendAssistantMessage(
                    requestId = requestId,
                    text = displayText,
                    badge = badge,
                    speakIfEnabled = settings.autoSpeak && fromVoice,
                    sourceName = webContext?.source,
                    sourceUrl = webContext?.url,
                    aiMode = mode.label
                )
            }.onFailure { err ->
                if (deviceAction != null) {
                    refreshLocalLists()
                    appendAssistantMessage(requestId, deviceAction.first, deviceAction.second, fromVoice, aiMode = mode.label)
                } else {
                    appendAssistantMessage(
                        requestId = requestId,
                        text = err.message ?: "API error aaya. Key aur internet check karo.",
                        badge = ActionResultBadge("API Error", settings.provider.displayName, false),
                        speakIfEnabled = false,
                        aiMode = mode.label
                    )
                }
            }
        }
    }

    private fun looksCurrentOrFactual(text: String): Boolean {
        val lower = text.lowercase(java.util.Locale.getDefault())
        return listOf("latest", "today", "news", "current", "score", "price", "who is", "kaun hai", "when", "date of", "capital", "exam date", "cutoff", "cut-off")
            .any { lower.contains(it) }
    }

    private fun appendAssistantMessage(
        requestId: Long,
        text: String,
        badge: ActionResultBadge?,
        speakIfEnabled: Boolean,
        sourceName: String? = null,
        sourceUrl: String? = null,
        aiMode: String? = null
    ) {
        if (requestId != requestCounter.get()) return
        val msg = ChatMessage(
            role = MessageRole.ASSISTANT,
            text = text,
            actionBadge = badge,
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            aiMode = aiMode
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
        stopGeneration()
        db.clearMessages()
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
    fun loadProviderApiKey(provider: com.nova.aiassistant.data.AiProvider): String =
        prefs.loadApiKey(provider)

    fun switchProvider(provider: com.nova.aiassistant.data.AiProvider) {
        val savedKey = prefs.loadApiKey(provider)
        val updated = _uiState.value.settings.copy(
            provider = provider,
            apiKey = savedKey,
            model = provider.defaultModel,
            baseUrl = provider.defaultBaseUrl
        )
        try {
            prefs.saveSettings(updated)
        } catch (error: Exception) {
            _uiState.update {
                it.copy(toastMessage = error.message ?: "Could not switch model securely.")
            }
            return
        }
        _uiState.update {
            it.copy(
                settings = updated,
                toastMessage = if (savedKey.isNotBlank()) "Switched to ${provider.displayName}"
                else "Switched to ${provider.displayName} — add key in Settings",
                status = computeStatus(it.isListening, it.isThinking, it.isSpeaking, savedKey)
            )
        }
    }

    fun saveSettings(newSettings: AppSettings) {
        try {
            prefs.saveSettings(newSettings)
        } catch (error: Exception) {
            _uiState.update {
                it.copy(toastMessage = error.message ?: "Secure storage unavailable. API key was not saved.")
            }
            return
        }

        voiceManager.setLocale(newSettings.voiceLocale)
        _uiState.update {
            it.copy(
                settings = newSettings,
                toastMessage = "Settings saved securely!",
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

    private fun tryLocalConversationalOrUtility(raw: String, userName: String): String? {
        val lower = raw.trim().lowercase(java.util.Locale.getDefault())
        val namePart = if (userName.isNotBlank()) " $userName" else ""
        val examPrefs = app.getSharedPreferences("laddoo_exam_prefs", android.content.Context.MODE_PRIVATE)
        val targetExam = examPrefs.getString("target_exam", "SSC CGL") ?: "SSC CGL"
        val offlineStudyResponse = OfflineStudyCoach.responseFor(raw, targetExam)
        val offlineMathAnswer = OfflineMathSolver.solve(raw)
        return when {
            offlineMathAnswer != null -> offlineMathAnswer
            offlineStudyResponse != null -> offlineStudyResponse
            lower.startsWith("remember ") || lower.startsWith("yaad rakhna ") || lower.startsWith("yaad rakh ") -> {
                val fact = raw.replace(Regex("(?i)^(remember|yaad rakhna|yaad rakh)\\s+(that|ki)?\\s*"), "").trim()
                if (fact.isNotBlank()) {
                    db.insertMemory(fact)
                    refreshLocalLists()
                    "Memory mein save kar diya: \"$fact\""
                } else null
            }
            lower.contains("time kya") || lower == "time" || lower.contains("kitne baje") -> {
                val t = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                "Abhi time hua hai **$t**."
            }
            lower.contains("date kya") || lower.contains("aaj ki date") || lower.contains("kaun sa din") || lower == "date" -> {
                val d = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                "Aaj **$d** hai."
            }
            lower.contains("nightly") || lower.contains("evening review") || lower.contains("aaj ka review") -> {
                val hp = app.getSharedPreferences("laddoo_health_prefs", android.content.Context.MODE_PRIVATE)
                val ep = app.getSharedPreferences("laddoo_exam_prefs", android.content.Context.MODE_PRIVATE)
                "Nightly Review:\n• Study Streak: ${ep.getInt("streak", 0)} din\n• Study Timer Today: ${ep.getInt("pomo_minutes_today", 0)} min\n• Steps: ${hp.getInt("steps_today", 0)}\n• Water: ${hp.getInt("water_glasses", 0)}/8 glasses\n• Memories saved: ${_uiState.value.memories.size}"
            }
            lower.contains("skin") && (lower.contains("irritat") || lower.contains("redness") || lower.contains("itch")) ->
                "Sensitive Skin Barrier Care (not medical diagnosis):\n1) Naye actives/fragranced products pause karo.\n2) Lukewarm water se gentle cleanser use karo.\n3) Simple fragrance-free barrier moisturizer lagao.\n4) Patch test zaroor karo; persistent redness/itching ke liye dermatologist se milo."
            !webSearchHelper.isSearchWorthy(raw) ->
                "Main badhiya hoon$namePart! Tum batao, kya help chahiye?"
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
            requestId = requestCounter.incrementAndGet(),
            text = brief,
            badge = ActionResultBadge("Morning Brief", "Audio Ready", true),
            speakIfEnabled = true,
            aiMode = "Briefing"
        )
    }

    fun clearPendingAttachment() {
        _uiState.update { it.copy(pendingAttachment = null) }
    }

    fun onAttachmentSelected(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val cr = app.contentResolver
                val mime = cr.getType(uri) ?: "application/octet-stream"
                var name = "attachment"
                var size = 0L
                cr.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                    }
                }

                val isImage = mime.startsWith("image/") ||
                    listOf(".jpg", ".jpeg", ".png", ".webp", ".heic").any { name.lowercase().endsWith(it) }

                if (isImage) {
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Photo open nahi ho payi.")
                    val boundsOpts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                    var sample = 1
                    val maxDim = 1280
                    while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                        sample *= 2
                    }
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                        ?: error("Image decode nahi ho payi.")
                    val stream = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, stream)
                    val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)
                    PendingAttachment(
                        name = name,
                        mimeType = mime,
                        sizeBytes = if (size > 0) size else bytes.size.toLong(),
                        isImage = true,
                        base64Image = base64
                    )
                } else {
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("File read nahi ho payi.")
                    val isPdf = mime == "application/pdf" || name.lowercase().endsWith(".pdf")
                    val rawText = if (isPdf) {
                        extractReadableTextFromPdfBytes(bytes)
                    } else {
                        String(bytes, Charsets.UTF_8)
                    }
                    val cleaned = rawText.replace(Regex("\\s+"), " ").trim().take(18000)
                    if (cleaned.length < 4) {
                        error(
                            if (isPdf) "Ye scanned/encrypted PDF lag rahi hai — iska text extract nahi ho paya. Photo/screenshot bhej do!"
                            else "File khaali ya unsupported format hai."
                        )
                    }
                    PendingAttachment(
                        name = name,
                        mimeType = mime,
                        sizeBytes = if (size > 0) size else bytes.size.toLong(),
                        isImage = false,
                        extractedText = cleaned
                    )
                }
            }.onSuccess { att ->
                _uiState.update {
                    it.copy(
                        pendingAttachment = att,
                        toastMessage = if (att.isImage) "Photo attach ho gayi: ${att.name}" else "File attach ho gayi: ${att.name}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(toastMessage = err.message ?: "Attachment add karne me error aaya.")
                }
            }
        }
    }

    private fun extractReadableTextFromPdfBytes(bytes: ByteArray): String {
        val raw = String(bytes, Charsets.ISO_8859_1)
        val matches = Regex("""\(([^()\\]*(?:\\.[^()\\]*)*)\)""").findAll(raw)
        val sb = StringBuilder()
        for (m in matches) {
            val part = m.groupValues[1]
                .replace("\\n", "\n")
                .replace("\\r", " ")
                .replace("\\t", " ")
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\\\", "\\")
                .filter { it.code in 32..126 || it == '\n' }
                .trim()
            if (part.length >= 2) {
                sb.append(part).append(' ')
                if (sb.length >= 18000) break
            }
        }
        return sb.toString()
    }

    private fun sendAttachedImage(
        attachment: PendingAttachment,
        prompt: String,
        fromVoice: Boolean
    ) {
        val requestId = requestCounter.incrementAndGet()
        val base64 = attachment.base64Image ?: return
        val userMsg = ChatMessage(
            role = MessageRole.USER,
            text = "🖼️ ${attachment.name}\n$prompt",
            aiMode = "Vision"
        )
        val userId = db.insertMessage(userMsg)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg.copy(id = userId),
                isThinking = true,
                status = AssistantStatus.THINKING
            )
        }

        val settings = _uiState.value.settings
        activeGenerationJob = viewModelScope.launch {
            val res = aiClient.solveImageWithGemini(
                settings = settings,
                jpegBase64 = base64,
                prompt = prompt
            )
            if (requestId != requestCounter.get()) return@launch
            res.onSuccess { answer ->
                appendAssistantMessage(
                    requestId = requestId,
                    text = answer,
                    badge = ActionResultBadge("Photo Analyzed", attachment.name, true),
                    speakIfEnabled = settings.autoSpeak && fromVoice,
                    aiMode = "Vision"
                )
            }.onFailure { err ->
                appendAssistantMessage(
                    requestId = requestId,
                    text = err.message ?: "Photo analyze karne ke liye Settings mein Google Gemini API key daalo.",
                    badge = ActionResultBadge("Vision Key Needed", "Settings -> Gemini", false),
                    speakIfEnabled = false,
                    aiMode = "Vision"
                )
            }
        }
    }

    fun solvePhotoDoubt(bitmap: android.graphics.Bitmap) {
        val requestId = requestCounter.incrementAndGet()
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 78, stream)
        val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)

        val userMsg = ChatMessage(role = MessageRole.USER, text = "📷 Photo doubt bheja — step by step solve karo!", aiMode = "Vision")
        val userId = db.insertMessage(userMsg)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg.copy(id = userId),
                isThinking = true,
                status = AssistantStatus.THINKING
            )
        }

        val settings = _uiState.value.settings
        activeGenerationJob = viewModelScope.launch {
            val res = aiClient.solveImageWithGemini(
                settings = settings,
                jpegBase64 = base64,
                prompt = "Solve this exam question or explain this image clearly step-by-step in simple Hinglish."
            )
            if (requestId != requestCounter.get()) return@launch
            res.onSuccess { answer ->
                appendAssistantMessage(
                    requestId = requestId,
                    text = answer,
                    badge = ActionResultBadge("Photo Solved", "Gemini Vision", true),
                    speakIfEnabled = false,
                    aiMode = "Vision"
                )
            }.onFailure { err ->
                appendAssistantMessage(
                    requestId = requestId,
                    text = err.message ?: "Photo solve karne ke liye Settings mein Google Gemini API key daalo.",
                    badge = ActionResultBadge("Vision Key Needed", "Settings -> Gemini", false),
                    speakIfEnabled = false,
                    aiMode = "Vision"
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
        activeGenerationJob?.cancel()
        voiceManager.release()
    }
}
