package com.inshirah.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** AES-256-GCM encryption using a non-exportable Android Keystore key. */
class AndroidKeystoreVaultCipher {
    fun encrypt(plainText: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(ASSOCIATED_DATA)
        val encrypted = cipher.doFinal(plainText)
        return ByteArrayOutputStream(1 + cipher.iv.size + encrypted.size).use { output ->
            output.write(FORMAT_VERSION)
            output.write(cipher.iv.size)
            output.write(cipher.iv)
            output.write(encrypted)
            output.toByteArray()
        }
    }

    fun decrypt(payload: ByteArray): ByteArray {
        require(payload.size >= MIN_PAYLOAD_SIZE) { "Encrypted personal data is incomplete." }
        val version = payload[0].toInt() and 0xFF
        require(version == FORMAT_VERSION) { "Unsupported encrypted personal data version." }
        val ivSize = payload[1].toInt() and 0xFF
        require(ivSize == GCM_IV_SIZE && payload.size > 2 + ivSize + GCM_TAG_SIZE) {
            "Encrypted personal data has an invalid format."
        }
        val iv = payload.copyOfRange(2, 2 + ivSize)
        val ciphertext = payload.copyOfRange(2 + ivSize, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val key = getExistingKey()
            ?: throw IllegalStateException("The Android Keystore key for personal records is unavailable.")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(ASSOCIATED_DATA)
        return cipher.doFinal(ciphertext)
    }

    private fun getExistingKey(): SecretKey? = synchronized(KEY_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey = synchronized(KEY_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@synchronized it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        generator.generateKey()
    }

    private companion object {
        val KEY_LOCK = Any()
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "com.inshirah.personal.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION = 1
        const val GCM_IV_SIZE = 12
        const val GCM_TAG_BITS = 128
        const val GCM_TAG_SIZE = GCM_TAG_BITS / 8
        const val MIN_PAYLOAD_SIZE = 2 + GCM_IV_SIZE + GCM_TAG_SIZE + 1
        val ASSOCIATED_DATA = "com.inshirah.app.personal-vault.v1".toByteArray(Charsets.UTF_8)
    }
}
