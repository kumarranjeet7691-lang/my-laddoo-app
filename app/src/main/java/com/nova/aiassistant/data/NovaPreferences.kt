package com.nova.aiassistant.data

import android.content.Context
import android.content.SharedPreferences
import com.nova.aiassistant.security.SecureKeyStore

class NovaPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nova_ai_prefs", Context.MODE_PRIVATE)
    private val secureStore = SecureKeyStore(context)

    fun loadSettings(): AppSettings {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.DEEPSEEK.id))
        val storedKey = prefs.getString(KEY_API_KEY, "") ?: ""
        var plainKey = secureStore.decrypt(storedKey)

        // Migrate legacy plaintext only after encryption succeeds. If secure storage is
        // unavailable, remove the insecure legacy value and require the user to re-enter it.
        if (plainKey.isNotBlank() && !secureStore.isEncrypted(storedKey)) {
            val encrypted = runCatching { secureStore.encrypt(plainKey) }.getOrNull()
            if (encrypted != null && secureStore.isEncrypted(encrypted)) {
                prefs.edit().putString(KEY_API_KEY, encrypted).apply()
            } else {
                prefs.edit().remove(KEY_API_KEY).apply()
                plainKey = ""
            }
        }

        val storedModel = prefs.getString(KEY_MODEL, null)
        // Existing installs may still have the retired Gemini 2.5 Flash model saved.
        // Migrate only that known retired default; preserve user-selected custom models.
        val model = if (
            provider == AiProvider.GEMINI &&
            (storedModel.isNullOrBlank() || storedModel == RETIRED_GEMINI_MODEL)
        ) {
            provider.defaultModel.also {
                prefs.edit().putString(KEY_MODEL, it).apply()
            }
        } else {
            storedModel ?: provider.defaultModel
        }

        return AppSettings(
            provider = provider,
            apiKey = plainKey,
            model = model,
            baseUrl = prefs.getString(KEY_BASE_URL, provider.defaultBaseUrl) ?: provider.defaultBaseUrl,
            voiceLocale = prefs.getString(KEY_VOICE_LOCALE, "en-IN") ?: "en-IN",
            autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            customInstructions = prefs.getString(
                KEY_CUSTOM_INSTRUCTIONS,
                "Reply naturally in Hinglish unless I ask in pure Hindi or English. Be sharp, helpful, and concise."
            ) ?: ""
        )
    }

    fun saveSettings(settings: AppSettings) {
        val trimmedKey = settings.apiKey.trim()
        val encryptedKey = if (trimmedKey.isBlank()) "" else secureStore.encrypt(trimmedKey)

        prefs.edit()
            .putString(KEY_PROVIDER, settings.provider.id)
            .putString(KEY_API_KEY, encryptedKey)
            .putString(KEY_MODEL, settings.model.trim().ifEmpty { settings.provider.defaultModel })
            .putString(KEY_BASE_URL, settings.baseUrl.trim().ifEmpty { settings.provider.defaultBaseUrl })
            .putString(KEY_VOICE_LOCALE, settings.voiceLocale)
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeak)
            .putString(KEY_USER_NAME, settings.userName.trim())
            .putString(KEY_CUSTOM_INSTRUCTIONS, settings.customInstructions.trim())
            .apply()
    }

    companion object {
        private const val RETIRED_GEMINI_MODEL = "gemini-2.5-flash"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_MODEL = "model"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_VOICE_LOCALE = "voice_locale"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_CUSTOM_INSTRUCTIONS = "custom_instructions"
    }
}
