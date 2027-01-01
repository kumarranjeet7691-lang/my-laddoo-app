package com.nova.aiassistant.security

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.Aead
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.integration.android.AndroidKeysetManager

/**
 * Hardware/OS Android Keystore-backed AES-256-GCM encryption via Google Tink.
 * Used to encrypt sensitive API credentials at rest inside app-private storage.
 */
class SecureKeyStore(context: Context) {
    private val aead: Aead? = runCatching {
        AeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, KEYSET_NAME, PREF_FILE)
            .withKeyTemplate(PredefinedAeadParameters.AES256_GCM)
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
        keysetHandle.getPrimitive(Aead::class.java)
    }.getOrNull()

    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        val engine = aead ?: return plainText
        return runCatching {
            val cipher = engine.encrypt(plainText.toByteArray(Charsets.UTF_8), ASSOCIATED_DATA)
            ENC_PREFIX + Base64.encodeToString(cipher, Base64.NO_WRAP)
        }.getOrDefault(plainText)
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith(ENC_PREFIX)) return storedValue // seamless legacy migration
        val engine = aead ?: return ""
        return runCatching {
            val raw = Base64.decode(storedValue.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            String(engine.decrypt(raw, ASSOCIATED_DATA), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun isEncrypted(storedValue: String): Boolean = storedValue.startsWith(ENC_PREFIX)

    companion object {
        private const val KEYSET_NAME = "my_laddoo_tink_keyset"
        private const val PREF_FILE = "my_laddoo_tink_prefs"
        private const val MASTER_KEY_URI = "android-keystore://my_laddoo_master_key"
        private const val ENC_PREFIX = "enc_v1:"
        private val ASSOCIATED_DATA = "my_laddoo_api_key".toByteArray(Charsets.UTF_8)
    }
}
