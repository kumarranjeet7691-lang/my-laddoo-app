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

    private val voiceManager = VoiceManager(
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
        apiKey.isBlank() -> AssistantStatus.OFFLINE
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

        // If user has no API key yet: run direct phone commands OR free live web search (DuckDuckGo + Wikipedia)!
        val settings = _uiState.value.settings
        if (settings.apiKey.isBlank()) {
            val offlineResult = actionExecutor.tryOfflineCommand(text)
            if (offlineResult != null) {
                refreshLocalLists()
                appendAssistantMessage(offlineResult.first, offlineResult.second, fromVoice)
            } else {
                viewModelScope.launch {
                    val webAnswer = webSearchHelper.lookup(text)
                    if (webAnswer != null) {
                        appendAssistantMessage(
                            text = "${webAnswer.title}:\n\n${webAnswer.summary}",
                            badge = ActionResultBadge("Online • ${webAnswer.source}", "No API key needed", true),
                            speakIfEnabled = fromVoice
                        )
                    } else {
                        val searchBadge = actionExecutor.execute(
                            JSONObject().put("type", "search").put("query", text)
                        )
                        appendAssistantMessage(
                            text = "Maine Google pe \"$text\" search kar diya hai! Aur smart AI replies ke liye Settings mein free Gemini/Groq API key bhi daal sakte ho.",
                            badge = searchBadge,
                            speakIfEnabled = fromVoice
                        )
                    }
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
