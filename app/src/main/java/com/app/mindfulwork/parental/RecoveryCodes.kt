package com.app.mindfulwork.parental

import java.security.SecureRandom

object RecoveryCodes {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val RAW_BYTES = 10

    fun generate(random: SecureRandom = SecureRandom()): String {
        val raw = ByteArray(RAW_BYTES)
        random.nextBytes(raw)
        return format(encode(raw))
    }

    fun normalize(code: String): String {
        val trimmed = code.trim().uppercase().removePrefix("MW-").removePrefix("MW")
        return trimmed
            .replace('I', '1')
            .replace('L', '1')
            .replace('O', '0')
            .replace('U', 'V')
            .filter { it in ALPHABET }
    }

    fun isWellFormed(code: String): Boolean = normalize(code).length == 16

    fun format(normalized: String): String {
        val compact = normalize(normalized)
        require(compact.length == 16) { "Recovery code must be 16 characters" }
        return "MW-${compact.substring(0, 4)}-${compact.substring(4, 8)}-${compact.substring(8, 12)}-${compact.substring(12, 16)}"
    }

    fun hash(code: String, salt: ByteArray = PinHasher.randomSalt()): PinRecord {
        val compact = normalize(code)
        require(compact.length == 16)
        val spec = javax.crypto.spec.PBEKeySpec(compact.toCharArray(), salt, 120_000, 256)
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return PinRecord(salt = salt, hash = factory.generateSecret(spec).encoded)
    }

    fun matches(code: String, record: PinRecord): Boolean {
        if (!isWellFormed(code)) return false
        val attempt = hash(code, record.salt)
        return PinHasher.constantTimeEquals(attempt.hash, record.hash)
    }

    private fun encode(raw: ByteArray): String {
        val bits = raw.joinToString("") { byte ->
            (byte.toInt() and 0xFF).toString(2).padStart(8, '0')
        }.padEnd(((raw.size * 8 + 4) / 5) * 5, '0')
        val out = StringBuilder()
        var i = 0
        while (i + 5 <= bits.length && out.length < 16) {
            val idx = bits.substring(i, i + 5).toInt(2)
            out.append(ALPHABET[idx])
            i += 5
        }
        return out.toString()
    }
}
