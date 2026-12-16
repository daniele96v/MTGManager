package com.mtgmanager.core.sync

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android CloudSessionStore backed by Android Keystore AES-256-GCM encryption.
 * Automatically migrates legacy plaintext entries (`persisted_cloud_state_v1`) to encrypted storage.
 */
class AndroidCloudSessionStore(
    context: Context,
) : CloudSessionStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun load(): PersistedCloudState {
        val encrypted = prefs.getString(KEY_STATE_ENCRYPTED, null)
        if (!encrypted.isNullOrBlank()) {
            val decrypted = runCatching { decrypt(encrypted) }.getOrNull()
            if (decrypted != null) {
                return runCatching { json.decodeFromString<PersistedCloudState>(decrypted) }
                    .getOrDefault(PersistedCloudState())
            }
        }

        // One-time transparent migration from legacy plaintext preference
        val legacyRaw = prefs.getString(KEY_STATE_LEGACY, null) ?: return PersistedCloudState()
        val migrated = runCatching { json.decodeFromString<PersistedCloudState>(legacyRaw) }
            .getOrDefault(PersistedCloudState())
        save(migrated)
        return migrated
    }

    override fun save(state: PersistedCloudState) {
        val serialized = json.encodeToString(state)
        val encrypted = runCatching { encrypt(serialized) }.getOrNull()
        val editor = prefs.edit().remove(KEY_STATE_LEGACY)
        if (encrypted != null) {
            editor.putString(KEY_STATE_ENCRYPTED, encrypted)
        }
        editor.apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return PAYLOAD_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        require(encoded.startsWith(PAYLOAD_PREFIX)) { "Invalid encrypted session format" }
        val raw = Base64.decode(encoded.removePrefix(PAYLOAD_PREFIX), Base64.NO_WRAP)
        require(raw.size > GCM_IV_LENGTH) { "Corrupted encrypted session payload" }
        val iv = raw.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = raw.copyOfRange(GCM_IV_LENGTH, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)
        return String(plaintext, StandardCharsets.UTF_8)
    }

    companion object {
        private const val PREFS_NAME = "mtgmanager_cloud_auth"
        private const val KEY_STATE_LEGACY = "persisted_cloud_state_v1"
        private const val KEY_STATE_ENCRYPTED = "persisted_cloud_state_v2_enc"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "mtgmanager_cloud_session_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PAYLOAD_PREFIX = "v2:"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
