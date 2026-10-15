package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class ParentalCryptoLogicTest {
    @Test
    fun pinHashRoundTrip() {
        val record = PinHasher.hash("246810")
        assertTrue(PinHasher.matches("246810", record))
        assertFalse(PinHasher.matches("246811", record))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("12345a"))
    }

    @Test
    fun recoveryCodeFormatsSixteenChars() {
        val code = RecoveryCodes.generate(SecureRandom(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)))
        assertTrue(code.startsWith("MW-"))
        assertEquals(5, code.split('-').size)
        assertTrue(RecoveryCodes.isWellFormed(code))
        val record = RecoveryCodes.hash(code)
        assertTrue(RecoveryCodes.matches(code.lowercase(), record))
        assertFalse(RecoveryCodes.matches("MW-0000-0000-0000-0000", record))
    }

    @Test
    fun pairingOfferRoundTripAndAckMac() {
        val offer = PairOffer(
            parentId = "aabbccddeeff0011",
            secret = ByteArray(32) { it.toByte() },
            publicKey = ByteArray(33) { 4 },
            pinSalt = ByteArray(16) { 1 },
            pinHash = ByteArray(32) { 2 },
            recoverySalt = ByteArray(16) { 3 },
            recoveryHash = ByteArray(32) { 4 }
        )
        val encoded = PairingMessages.encodeOffer(offer)
        val decoded = PairingMessages.decodeOffer(encoded)
        assertNotNull(decoded)
        assertEquals(offer.parentId, decoded!!.parentId)
        assertTrue(offer.secret.contentEquals(decoded.secret))
        assertTrue(encoded.startsWith("MW1|pair|"))

        val childId = "1122334455667788"
        val mac = PairingMessages.ackMac(offer.secret, childId, offer.parentId)
        val ack = PairAck(childId, offer.parentId, mac)
        val ackRaw = PairingMessages.encodeAck(ack)
        val ackDecoded = PairingMessages.decodeAck(ackRaw)!!
        assertTrue(PairingMessages.verifyAck(offer.secret, offer.parentId, ackDecoded))
        assertFalse(
            PairingMessages.verifyAck(
                ByteArray(32) { 9 },
                offer.parentId,
                ackDecoded
            )
        )
        assertEquals(null, PairingMessages.decodeOffer("not-a-qr"))
        assertNotEquals(encoded, ackRaw)
    }
}
