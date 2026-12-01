package com.example.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object GeminiApiKeyStore {
    private const val PREFERENCES_NAME = "gemini_credentials"
    private const val API_KEY_KEY = "encrypted_api_key"
    private const val KEY_ALIAS = "german_c1_gemini_api_key_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12

    @Volatile
    private var applicationContext: Context? = null

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    /**
     * True only when a saved key exists AND decrypts (D-22): a corrupt saved
     * value used to count as "has key" while every AI call failed on it.
     */
    fun hasApiKey(): Boolean = getApiKey() != null

    fun saveApiKey(value: String) {
        val apiKey = value.trim()
        require(apiKey.length >= 20) { "Enter a valid Gemini API key." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + encrypted
        val saved = preferences().edit()
            .putString(API_KEY_KEY, Base64.encodeToString(payload, Base64.NO_WRAP))
            .commit()
        check(saved) { "The Gemini API key could not be saved securely." }
    }

    /**
     * Returns the saved API key, or null when none is saved OR the saved value
     * is corrupt/undecryptable (D-22 + E-P2-8, 29 Nov 2026): a corrupt key used
     * to throw out of here — only the Base64 step was guarded, so a GCM/AEAD
     * tag failure (or any other decrypt failure) crashed the caller. Returning
     * null lets [requireApiKey] surface its friendly re-enter message instead,
     * and saving a new key overwrites the corrupt value.
     */
    fun getApiKey(): String? {
        val encoded = readEncryptedValue() ?: return null
        val payload = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (error: IllegalArgumentException) {
            // Corrupt saved value — treat as no key, not a crash.
            return null
        }
        if (payload.size <= IV_LENGTH) return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(128, payload.copyOfRange(0, IV_LENGTH))
            )
            cipher.doFinal(payload.copyOfRange(IV_LENGTH, payload.size)).toString(Charsets.UTF_8)
        } catch (error: GeneralSecurityException) {
            // GCM/AEAD tag failure (tampered or undecryptable key), bad key or
            // bad parameters — the saved key is unusable; treat as no key.
            null
        }
    }

    fun requireApiKey(): String = getApiKey()
        ?.takeIf(String::isNotBlank)
        ?: throw IllegalStateException("Gemini API-Schlüssel fehlt. Füge deinen Schlüssel unter Profil > Gemini API hinzu, bevor du KI-Funktionen nutzt.")

    fun clearApiKey() {
        val removed = preferences().edit().remove(API_KEY_KEY).commit()
        check(removed) { "The saved Gemini API key could not be removed." }
    }

    private fun readEncryptedValue(): String? =
        preferences().getString(API_KEY_KEY, null)

    private fun preferences() = requireContext()
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private fun requireContext(): Context = applicationContext
        ?: throw IllegalStateException("GeminiApiKeyStore has not been initialized.")

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return keyGenerator.generateKey()
    }
}
