package com.nova.aiassistant.security

import android.content.Context

/**
 * Secure persistence for the local app-lock PIN.
 *
 * New values are encrypted with a purpose-specific AES-GCM AAD label. The
 * earlier plaintext preference is migrated on read and removed after the
 * encrypted replacement is successfully written.
 */
class AppLockPinStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureStore = SecureKeyStore(context)

    @Synchronized
    fun loadPin(): String {
        val encrypted = prefs.getString(KEY_PIN_ENCRYPTED, null).orEmpty()
        if (encrypted.isNotBlank()) {
            val pin = secureStore.decrypt(encrypted, PIN_PURPOSE)
            if (pin.matches(PIN_PATTERN)) return pin

            // Do not keep a lock enabled if its credential can no longer be decrypted.
            prefs.edit()
                .remove(KEY_PIN_ENCRYPTED)
                .putBoolean(KEY_PIN_ENABLED, false)
                .apply()
            return ""
        }

        val legacyPin = prefs.getString(KEY_PIN_LEGACY, null).orEmpty()
        if (!legacyPin.matches(PIN_PATTERN)) return ""

        val migrated = runCatching { secureStore.encrypt(legacyPin, PIN_PURPOSE) }.getOrNull()
        if (migrated.isNullOrBlank() || !secureStore.isEncrypted(migrated)) {
            prefs.edit()
                .remove(KEY_PIN_LEGACY)
                .putBoolean(KEY_PIN_ENABLED, false)
                .apply()
            return ""
        }

        prefs.edit()
            .putString(KEY_PIN_ENCRYPTED, migrated)
            .remove(KEY_PIN_LEGACY)
            .apply()
        return legacyPin
    }

    @Synchronized
    fun savePin(pin: String): Boolean {
        if (!pin.matches(PIN_PATTERN)) return false
        val encrypted = runCatching { secureStore.encrypt(pin, PIN_PURPOSE) }.getOrNull()
        if (encrypted.isNullOrBlank() || !secureStore.isEncrypted(encrypted)) return false

        prefs.edit()
            .putString(KEY_PIN_ENCRYPTED, encrypted)
            .remove(KEY_PIN_LEGACY)
            .apply()
        return true
    }

    @Synchronized
    fun isEnabled(): Boolean = prefs.getBoolean(KEY_PIN_ENABLED, false)

    @Synchronized
    fun setEnabled(enabled: Boolean): Boolean {
        if (enabled && loadPin().isBlank()) return false
        prefs.edit().putBoolean(KEY_PIN_ENABLED, enabled).apply()
        return true
    }

    companion object {
        private const val PREFS_NAME = "laddoo_lock_prefs"
        private const val KEY_PIN_ENABLED = "pin_enabled"
        private const val KEY_PIN_LEGACY = "pin_code"
        private const val KEY_PIN_ENCRYPTED = "pin_code_enc"
        private const val PIN_PURPOSE = "my_laddoo_app_lock_pin"
        private val PIN_PATTERN = Regex("""\d{4}""")
    }
}
