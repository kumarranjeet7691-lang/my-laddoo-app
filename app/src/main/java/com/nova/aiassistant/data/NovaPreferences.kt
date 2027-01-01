package com.nova.aiassistant.data

import android.content.Context
import android.content.SharedPreferences
import com.nova.aiassistant.security.SecureKeyStore

class NovaPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nova_ai_prefs", Context.MODE_PRIVATE)
    private val secureStore = SecureKeyStore(context)

    @Synchronized
    fun loadSettings(): AppSettings {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.id))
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
            apiKey = loadApiKey(provider),
            model = model,
            baseUrl = prefs.getString(KEY_BASE_URL, provider.defaultBaseUrl) ?: provider.defaultBaseUrl,
            voiceLocale = prefs.getString(KEY_VOICE_LOCALE, "en-IN") ?: "en-IN",
            appLanguage = prefs.getString(KEY_APP_LANGUAGE, "en") ?: "en",
            autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, false),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            customInstructions = prefs.getString(
                KEY_CUSTOM_INSTRUCTIONS,
                "Reply clearly and naturally in proper English. Be sharp, helpful, and concise."
            ) ?: ""
        )
    }

    /**
     * Loads one provider's key. Each provider has an independent encrypted slot,
     * so switching providers never replaces another provider's credential.
     */
    @Synchronized
    fun loadApiKey(provider: AiProvider): String {
        val providerKeyName = apiKeyPreferenceKey(provider)
        val providerStored = prefs.getString(providerKeyName, null)

        if (providerStored != null) {
            return decryptAndUpgrade(providerStored, providerKeyName)
        }

        // One-time migration from the older single api_key slot. That slot belonged
        // to the provider selected when the old app last saved Settings.
        val legacyProviderId = prefs.getString(KEY_PROVIDER, AiProvider.DEEPSEEK.id)
        val legacyStored = prefs.getString(KEY_LEGACY_API_KEY, null)
        if (legacyStored.isNullOrBlank() || legacyProviderId != provider.id) return ""

        val plainKey = secureStore.decrypt(legacyStored)
        if (plainKey.isBlank()) {
            prefs.edit().remove(KEY_LEGACY_API_KEY).apply()
            return ""
        }

        val encrypted = runCatching { secureStore.encrypt(plainKey) }.getOrNull()
        if (encrypted.isNullOrBlank() || !secureStore.isEncrypted(encrypted)) {
            prefs.edit().remove(KEY_LEGACY_API_KEY).apply()
            return ""
        }

        prefs.edit()
            .putString(providerKeyName, encrypted)
            .remove(KEY_LEGACY_API_KEY)
            .apply()
        return plainKey
    }

    private fun decryptAndUpgrade(storedValue: String, preferenceName: String): String {
        if (storedValue.isBlank()) return ""
        val plainKey = secureStore.decrypt(storedValue)
        if (plainKey.isBlank()) {
            prefs.edit().remove(preferenceName).apply()
            return ""
        }

        // Upgrade any plaintext value found in a provider-specific slot. Never leave
        // it behind when secure storage is unavailable.
        if (!secureStore.isEncrypted(storedValue)) {
            val encrypted = runCatching { secureStore.encrypt(plainKey) }.getOrNull()
            if (encrypted != null && secureStore.isEncrypted(encrypted)) {
                prefs.edit().putString(preferenceName, encrypted).apply()
            } else {
                prefs.edit().remove(preferenceName).apply()
                return ""
            }
        }
        return plainKey
    }

    @Synchronized
    fun saveSettings(settings: AppSettings) {
        val trimmedKey = settings.apiKey.trim()
        val providerKeyName = apiKeyPreferenceKey(settings.provider)
        val encryptedKey = if (trimmedKey.isBlank()) null else secureStore.encrypt(trimmedKey)

        val editor = prefs.edit()
            .putString(KEY_PROVIDER, settings.provider.id)
            .putString(KEY_MODEL, settings.model.trim().ifEmpty { settings.provider.defaultModel })
            .putString(KEY_BASE_URL, settings.baseUrl.trim().ifEmpty { settings.provider.defaultBaseUrl })
            .putString(KEY_VOICE_LOCALE, settings.voiceLocale)
            .putString(KEY_APP_LANGUAGE, settings.appLanguage)
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeak)
            .putString(KEY_USER_NAME, settings.userName.trim())
            .putString(KEY_CUSTOM_INSTRUCTIONS, settings.customInstructions.trim())
            .remove(KEY_LEGACY_API_KEY)

        if (encryptedKey.isNullOrBlank()) {
            editor.remove(providerKeyName)
        } else {
            editor.putString(providerKeyName, encryptedKey)
        }
        editor.apply()
    }

    private fun apiKeyPreferenceKey(provider: AiProvider): String =
        "$KEY_API_KEY_PREFIX${provider.id}"

    companion object {
        private const val RETIRED_GEMINI_MODEL = "gemini-2.5-flash"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_LEGACY_API_KEY = "api_key"
        private const val KEY_API_KEY_PREFIX = "api_key_"
        private const val KEY_MODEL = "model"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_VOICE_LOCALE = "voice_locale"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_CUSTOM_INSTRUCTIONS = "custom_instructions"
    }
}
