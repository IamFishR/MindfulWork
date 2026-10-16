package com.app.mindfulwork.parental

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class RulesPayload(
    val parentId: String,
    val rules: ParentalRules
)

object RulesMessages {
    fun encode(parentId: String, rules: ParentalRules, secret: ByteArray): String {
        val json = PairingMessages.b64(rules.toJson().toByteArray(Charsets.UTF_8))
        val mac = macBytes(secret, parentId, json)
        return listOf(PairingMessages.VERSION, "rules", parentId, json, PairingMessages.b64(mac))
            .joinToString("|")
    }

    fun decode(raw: String, secret: ByteArray, expectedParentId: String? = null): RulesPayload? {
        val parts = raw.trim().split('|')
        if (parts.size != 5) return null
        if (parts[0] != PairingMessages.VERSION || parts[1] != "rules") return null
        if (parts[2].length != 16) return null
        if (expectedParentId != null && parts[2] != expectedParentId) return null
        val jsonBytes = PairingMessages.unb64(parts[3]) ?: return null
        val mac = PairingMessages.unb64(parts[4]) ?: return null
        val expected = macBytes(secret, parts[2], parts[3])
        if (!PinHasher.constantTimeEquals(expected, mac)) return null
        val json = String(jsonBytes, Charsets.UTF_8)
        return RulesPayload(parts[2], ParentalRules.fromJson(json))
    }

    private fun macBytes(secret: ByteArray, parentId: String, jsonB64: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        return mac.doFinal("rules|$parentId|$jsonB64".toByteArray(Charsets.UTF_8))
    }
}
