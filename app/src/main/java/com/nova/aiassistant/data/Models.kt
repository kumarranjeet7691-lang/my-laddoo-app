package com.nova.aiassistant.data

enum class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val defaultBaseUrl: String,
    val keyHint: String,
    val isFreeTier: Boolean = false
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultModel = "gemini-3.5-flash-lite",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        keyHint = "AIza...",
        isFreeTier = true
    ),
    GROQ(
        id = "groq",
        displayName = "Groq (Ultra Fast)",
        defaultModel = "llama-3.3-70b-versatile",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        keyHint = "gsk_...",
        isFreeTier = true
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter (Free Models)",
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        keyHint = "sk-or-...",
        isFreeTier = true
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek AI",
        defaultModel = "deepseek-chat",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        keyHint = "sk-...",
        isFreeTier = false
    ),
    QWEN(
        id = "qwen",
        displayName = "Qwen (Alibaba)",
        defaultModel = "qwen-plus",
        defaultBaseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        keyHint = "sk-...",
        isFreeTier = false
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI / Custom",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1",
        keyHint = "sk-...",
        isFreeTier = false
    );

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

enum class MessageRole(val value: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system");

    companion object {
        fun fromValue(v: String): MessageRole =
            entries.firstOrNull { it.value == v } ?: ASSISTANT
    }
}

data class ActionResultBadge(
    val label: String,
    val detail: String,
    val success: Boolean
)

enum class AiMode(val id: String, val label: String) {
    SMART("smart", "Smart"),
    THINKING("thinking", "Thinking"),
    WEB_SEARCH("web", "Web Search"),
    DEEP_RESEARCH("research", "Deep Research");

    companion object {
        fun fromId(id: String?): AiMode =
            entries.firstOrNull { it.id == id } ?: SMART
    }
}

data class ChatMessage(
    val id: Long = 0,
    val role: MessageRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionBadge: ActionResultBadge? = null,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val aiMode: String? = null
)

data class NovaNote(
    val id: Long = 0,
    val title: String,
    val content: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class MemoryFact(
    val id: Long = 0,
    val fact: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppSettings(
    val provider: AiProvider = AiProvider.GEMINI,
    val apiKey: String = "",
    val model: String = AiProvider.GEMINI.defaultModel,
    val baseUrl: String = AiProvider.GEMINI.defaultBaseUrl,
    val voiceLocale: String = "en-IN",
    val appLanguage: String = "en",
    val autoSpeak: Boolean = false,
    val userName: String = "",
    val customInstructions: String = "Reply clearly and naturally in proper English. Be sharp, helpful, and concise."
)

enum class AssistantStatus(val label: String) {
    READY("Ready • AI Mode"),
    READY_ONLINE("Offline tools ready • AI key needed"),
    LISTENING("Listening..."),
    THINKING("Thinking..."),
    SPEAKING("Speaking..."),
    OFFLINE("Offline")
}
