package io.astromg01.renderplus.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AiConnectionSettings(
    val baseUrl: String = "https://openrouter.ai/api/v1",
    val model: String = "openai/gpt-5.2",
    val apiKey: String = ""
)

class AiConnectionStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("renderplus_ai_connection", Context.MODE_PRIVATE)

    fun load(): AiConnectionSettings = AiConnectionSettings(
        baseUrl = preferences.getString(KEY_BASE_URL, "https://openrouter.ai/api/v1").orEmpty(),
        model = preferences.getString(KEY_MODEL, "openai/gpt-5.2").orEmpty(),
        apiKey = decryptKey()
    )

    fun save(settings: AiConnectionSettings) {
        val normalizedUrl = settings.baseUrl.trim().trimEnd('/')
        require(normalizedUrl.startsWith("https://", ignoreCase = true)) {
            "Use an HTTPS API endpoint to protect the connection."
        }
        require(settings.model.isNotBlank()) { "Enter a model ID." }
        val suppliedKey = settings.apiKey.trim()
        if (suppliedKey.isNotEmpty()) encryptAndStoreKey(suppliedKey)
        preferences.edit()
            .putString(KEY_BASE_URL, normalizedUrl)
            .putString(KEY_MODEL, settings.model.trim())
            .apply()
    }

    fun hasApiKey(): Boolean = decryptKey().isNotBlank()

    private fun encryptAndStoreKey(value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(KEY_ENCRYPTED, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    private fun decryptKey(): String {
        val encryptedValue = preferences.getString(KEY_ENCRYPTED, null) ?: return ""
        val encodedIv = preferences.getString(KEY_IV, null) ?: return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            val encrypted = Base64.decode(encryptedValue, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "renderplus.ai.director.key.v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
        private const val KEY_ENCRYPTED = "api_key_encrypted"
        private const val KEY_IV = "api_key_iv"
    }
}
