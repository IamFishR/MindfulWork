package com.app.mindfulwork.parental

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ParentalCrypto {
    private val store: KeyStore = KeyStore.getInstance(ANDROID).apply { load(null) }

    fun aesKey(): SecretKey {
        if (store.containsAlias(AES_ALIAS)) {
            return (store.getEntry(AES_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID)
        gen.init(
            KeyGenParameterSpec.Builder(
                AES_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    fun parentKeyPair(): KeyPair {
        if (store.containsAlias(EC_ALIAS)) {
            val entry = store.getEntry(EC_ALIAS, null) as KeyStore.PrivateKeyEntry
            return KeyPair(entry.certificate.publicKey, entry.privateKey)
        }
        val gen = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID)
        gen.initialize(
            KeyGenParameterSpec.Builder(EC_ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
        )
        return gen.generateKeyPair()
    }

    fun parentPublicKey(): PublicKey = parentKeyPair().public

    fun parentPrivateKey(): PrivateKey = parentKeyPair().private

    fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey())
        val iv = cipher.iv
        val data = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + data
    }

    fun decrypt(blob: ByteArray): ByteArray {
        require(blob.isNotEmpty()) { "empty blob" }
        val ivSize = blob[0].toInt() and 0xFF
        require(ivSize in 12..16) { "bad iv" }
        val iv = blob.copyOfRange(1, 1 + ivSize)
        val data = blob.copyOfRange(1 + ivSize, blob.size)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, aesKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(data)
    }

    fun wipe() {
        runCatching { store.deleteEntry(AES_ALIAS) }
        runCatching { store.deleteEntry(EC_ALIAS) }
    }

    companion object {
        private const val ANDROID = "AndroidKeyStore"
        private const val AES_ALIAS = "mw_parental_aes"
        private const val EC_ALIAS = "mw_parent_identity"
        private const val AES_GCM = "AES/GCM/NoPadding"
    }
}
