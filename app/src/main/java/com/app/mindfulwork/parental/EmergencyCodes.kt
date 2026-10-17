package com.app.mindfulwork.parental

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class EmergencyMatch(
    val key: String,
    val durationMin: Int
)

object EmergencyCodes {
    const val STEP_MS = 5L * 60L * 1000L
    val DURATIONS = listOf(15, 30, 60)
    const val MAX_TRIES = 5
    const val LOCKOUT_MS = 15L * 60L * 1000L
    const val DIGITS = 6

    fun step(epochMs: Long): Long = epochMs / STEP_MS

    fun generate(secret: ByteArray, epochMs: Long, durationMin: Int): String =
        digits(hmac(secret, "emg|${step(epochMs)}|$durationMin"))

    fun remainingMs(epochMs: Long): Long = STEP_MS - (epochMs % STEP_MS)

    fun verify(
        secret: ByteArray,
        epochMs: Long,
        entered: String,
        usedKeys: Set<String>
    ): EmergencyMatch? {
        val code = entered.filter { it.isDigit() }
        if (code.length != DIGITS) return null
        val current = step(epochMs)
        for (delta in -1L..1L) {
            val s = current + delta
            if (s < 0) continue
            for (duration in DURATIONS) {
                val key = "$s|$duration"
                if (key in usedKeys) continue
                val expected = digits(hmac(secret, "emg|$s|$duration"))
                if (PinHasher.constantTimeEquals(expected.toByteArray(), code.toByteArray())) {
                    return EmergencyMatch(key = key, durationMin = duration)
                }
            }
        }
        return null
    }

    fun triesLeft(fails: Int): Int = (MAX_TRIES - fails).coerceAtLeast(0)

    fun isLockedOut(lockUntilEpochMs: Long, nowEpochMs: Long): Boolean =
        nowEpochMs < lockUntilEpochMs

    fun afterFailedTry(fails: Int, nowEpochMs: Long): Pair<Int, Long> {
        val next = fails + 1
        val lockUntil = if (next >= MAX_TRIES) nowEpochMs + LOCKOUT_MS else 0L
        return next to lockUntil
    }

    private fun hmac(secret: ByteArray, message: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8))
    }

    private fun digits(hmac: ByteArray): String {
        val offset = hmac.last().toInt() and 0x0f
        val binary = ((hmac[offset].toInt() and 0x7f) shl 24) or
            ((hmac[offset + 1].toInt() and 0xff) shl 16) or
            ((hmac[offset + 2].toInt() and 0xff) shl 8) or
            (hmac[offset + 3].toInt() and 0xff)
        val mod = 1_000_000
        val value = binary % mod
        return value.toString().padStart(DIGITS, '0')
    }

    fun grouped(code: String): String {
        val digits = code.filter { it.isDigit() }.take(DIGITS).padEnd(DIGITS, ' ')
        return digits.chunked(3).joinToString(" ")
    }
}
