package com.nova.aiassistant.security

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager

/**
 * Android Keystore-backed AES-256-GCM encryption via Google Tink.
 *
 * Security contract:
 * - Never return or persist plaintext when encryption is unavailable.
 * - Legacy plaintext values may be read for migration, but callers must only
 *   replace them after a successful encrypted write.
 * - Decryption failures return an empty value; callers should prompt the user
 *   to enter the credential again rather than silently using corrupted data.
 */
class SecureKeyStore(context: Context) {
    private val aead: Aead? = runCatching {
        AeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, KEYSET_NAME, PREF_FILE)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
        keysetHandle.getPrimitive(Aead::class.java)
    }.getOrNull()

    /**
     * Encrypts a credential or fails closed. The caller must not persist the
     * value unless this function succeeds.
     */
    @Throws(IllegalStateException::class)
    fun encrypt(plainText: String, purpose: String = API_KEY_PURPOSE): String {
        if (plainText.isBlank()) return ""
        val engine = aead ?: throw IllegalStateException("Secure storage is unavailable. API key was not saved.")
        return try {
            val cipher = engine.encrypt(plainText.toByteArray(Charsets.UTF_8), purpose.toByteArray(Charsets.UTF_8))
            ENC_PREFIX + Base64.encodeToString(cipher, Base64.NO_WRAP)
        } catch (error: Exception) {
            throw IllegalStateException("Could not encrypt API key. API key was not saved.", error)
        }
    }

    /**
     * Reads encrypted values. Unprefixed values are returned only to support
     * one-time legacy migration by NovaPreferences.
     */
    fun decrypt(storedValue: String, purpose: String = API_KEY_PURPOSE): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith(ENC_PREFIX)) return storedValue
        val engine = aead ?: return ""
        return runCatching {
            val raw = Base64.decode(storedValue.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            String(engine.decrypt(raw, purpose.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun isEncrypted(storedValue: String): Boolean = storedValue.startsWith(ENC_PREFIX)

    companion object {
        private const val KEYSET_NAME = "my_laddoo_tink_keyset"
        private const val PREF_FILE = "my_laddoo_tink_prefs"
        private const val MASTER_KEY_URI = "android-keystore://my_laddoo_master_key"
        private const val ENC_PREFIX = "enc_v1:"
        private const val API_KEY_PURPOSE = "my_laddoo_api_key"
    }
}
