package com.app.mindfulwork.parental

import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    const val PIN_LENGTH = 6
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun isValidPin(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it.isDigit() }

    fun hash(pin: String, salt: ByteArray = randomSalt()): PinRecord {
        require(isValidPin(pin)) { "PIN must be $PIN_LENGTH digits" }
        val spec: KeySpec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return PinRecord(salt = salt, hash = hash)
    }

    fun matches(pin: String, record: PinRecord): Boolean {
        if (!isValidPin(pin)) return false
        val attempt = hash(pin, record.salt)
        return constantTimeEquals(attempt.hash, record.hash)
    }

    fun randomSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }
}

data class PinRecord(
    val salt: ByteArray,
    val hash: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PinRecord) return false
        return salt.contentEquals(other.salt) && hash.contentEquals(other.hash)
    }

    override fun hashCode(): Int = 31 * salt.contentHashCode() + hash.contentHashCode()
}
