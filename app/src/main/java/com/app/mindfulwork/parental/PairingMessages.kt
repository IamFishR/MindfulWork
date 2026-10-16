package com.app.mindfulwork.parental

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class PairOffer(
    val parentId: String,
    val secret: ByteArray,
    val publicKey: ByteArray,
    val pinSalt: ByteArray,
    val pinHash: ByteArray,
    val recoverySalt: ByteArray,
    val recoveryHash: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PairOffer) return false
        return parentId == other.parentId &&
            secret.contentEquals(other.secret) &&
            publicKey.contentEquals(other.publicKey) &&
            pinSalt.contentEquals(other.pinSalt) &&
            pinHash.contentEquals(other.pinHash) &&
            recoverySalt.contentEquals(other.recoverySalt) &&
            recoveryHash.contentEquals(other.recoveryHash)
    }

    override fun hashCode(): Int =
        parentId.hashCode() * 31 + secret.contentHashCode()
}

data class PairAck(
    val childId: String,
    val parentId: String,
    val mac: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PairAck) return false
        return childId == other.childId && parentId == other.parentId && mac.contentEquals(other.mac)
    }

    override fun hashCode(): Int = childId.hashCode() * 31 + parentId.hashCode()
}

object PairingMessages {
    const val VERSION = "MW1"
    const val SECRET_BYTES = 32

    fun newDeviceId(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(8)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun newSecret(random: SecureRandom = SecureRandom()): ByteArray {
        val secret = ByteArray(SECRET_BYTES)
        random.nextBytes(secret)
        return secret
    }

    fun secretForOffer(
        existing: ByteArray?,
        alreadyPaired: Boolean,
        mint: () -> ByteArray = { newSecret() }
    ): ByteArray {
        if (alreadyPaired || existing == null || existing.size != SECRET_BYTES) return mint()
        return existing
    }

    fun encodeOffer(offer: PairOffer): String = listOf(
        VERSION,
        "pair",
        offer.parentId,
        b64(offer.secret),
        b64(offer.publicKey),
        b64(offer.pinSalt),
        b64(offer.pinHash),
        b64(offer.recoverySalt),
        b64(offer.recoveryHash)
    ).joinToString("|")

    fun decodeOffer(raw: String): PairOffer? {
        val parts = raw.trim().split('|')
        if (parts.size != 9) return null
        if (parts[0] != VERSION || parts[1] != "pair") return null
        val secret = unb64(parts[3]) ?: return null
        val pub = unb64(parts[4]) ?: return null
        val pinSalt = unb64(parts[5]) ?: return null
        val pinHash = unb64(parts[6]) ?: return null
        val recSalt = unb64(parts[7]) ?: return null
        val recHash = unb64(parts[8]) ?: return null
        if (secret.size != SECRET_BYTES) return null
        if (parts[2].length != 16) return null
        return PairOffer(parts[2], secret, pub, pinSalt, pinHash, recSalt, recHash)
    }

    fun encodeAck(ack: PairAck): String = listOf(
        VERSION,
        "ack",
        ack.childId,
        ack.parentId,
        b64(ack.mac)
    ).joinToString("|")

    fun decodeAck(raw: String): PairAck? {
        val parts = raw.trim().split('|')
        if (parts.size != 5) return null
        if (parts[0] != VERSION || parts[1] != "ack") return null
        val mac = unb64(parts[4]) ?: return null
        if (parts[2].length != 16 || parts[3].length != 16) return null
        return PairAck(parts[2], parts[3], mac)
    }

    fun ackMac(secret: ByteArray, childId: String, parentId: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        return mac.doFinal("ack|$childId|$parentId".toByteArray(Charsets.UTF_8))
    }

    fun verifyAck(secret: ByteArray, expectedParentId: String, ack: PairAck): Boolean {
        if (ack.parentId != expectedParentId) return false
        val expected = ackMac(secret, ack.childId, ack.parentId)
        return PinHasher.constantTimeEquals(expected, ack.mac)
    }

    fun b64(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    fun unb64(value: String): ByteArray? = runCatching {
        Base64.getUrlDecoder().decode(value)
    }.getOrNull()
}
