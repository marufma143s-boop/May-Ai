package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SecureCredentialStore"
private const val PREFS_NAME = "maya_secure_credentials"
private const val KEY_ALIAS = "maya_ai_aes_master_key"
private const val KEY_GEMINI = "enc_gemini_api_key"
private const val KEY_ELEVENLABS = "enc_elevenlabs_api_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_LENGTH = 128

/**
 * Hardware-backed Android Keystore AES-GCM credential store.
 * Securely stores user-entered Google AI Studio Gemini API Key and optional ElevenLabs API Key locally.
 */
class SecureCredentialStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun saveSecret(prefKey: String, rawKey: String): Boolean {
        return try {
            val trimmed = rawKey.trim()
            if (trimmed.isEmpty()) {
                prefs.edit().remove(prefKey).commit()
                return true
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(prefKey, encoded).commit()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt credential", e)
            false
        }
    }

    private fun getSecret(prefKey: String): String {
        val encoded = prefs.getString(prefKey, null) ?: return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return ""
            val ivLen = combined[0].toInt() and 0xFF
            if (combined.size <= 1 + ivLen) return ""
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt credential", e)
            ""
        }
    }

    fun saveGeminiApiKey(rawKey: String): Boolean = saveSecret(KEY_GEMINI, rawKey)
    fun getGeminiApiKey(): String = getSecret(KEY_GEMINI)
    fun hasGeminiKey(): Boolean = getGeminiApiKey().isNotBlank()

    fun saveElevenLabsApiKey(rawKey: String): Boolean = saveSecret(KEY_ELEVENLABS, rawKey)
    fun getElevenLabsApiKey(): String = getSecret(KEY_ELEVENLABS)
    fun hasElevenLabsKey(): Boolean = getElevenLabsApiKey().isNotBlank()

    fun clearAll() {
        prefs.edit().clear().commit()
    }
}
