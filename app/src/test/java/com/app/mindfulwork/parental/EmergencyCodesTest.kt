package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyCodesTest {
    private val secret = ByteArray(32) { it.toByte() }

    @Test
    fun codeMatchesOnceForChosenDuration() {
        val now = 1_700_000_000_000L
        val code = EmergencyCodes.generate(secret, now, 30)
        assertEquals(6, code.length)
        val match = EmergencyCodes.verify(secret, now, code, emptySet())
        assertNotNull(match)
        assertEquals(30, match!!.durationMin)
        assertNull(EmergencyCodes.verify(secret, now, code, setOf(match.key)))
        assertNull(EmergencyCodes.verify(secret, now, "000000", emptySet()))
    }

    @Test
    fun fiveWrongTriesLockOut() {
        var fails = 0
        var lockUntil = 0L
        val now = 10_000L
        repeat(EmergencyCodes.MAX_TRIES) {
            val next = EmergencyCodes.afterFailedTry(fails, now)
            fails = next.first
            lockUntil = next.second
        }
        assertEquals(0, EmergencyCodes.triesLeft(fails))
        assertTrue(EmergencyCodes.isLockedOut(lockUntil, now))
        assertEquals(now + EmergencyCodes.LOCKOUT_MS, lockUntil)
    }

    @Test
    fun rulesQrRoundTrip() {
        val rules = ParentalRules(bedtimeOn = true, blocked = listOf("com.tiktok"), limits = mapOf("ig" to 20))
        val parentId = "aabbccddeeff0011"
        val encoded = RulesMessages.encode(parentId, rules, secret)
        val decoded = RulesMessages.decode(encoded, secret, parentId)!!
        assertEquals(parentId, decoded.parentId)
        assertTrue(decoded.rules.bedtimeOn)
        assertEquals(listOf("com.tiktok"), decoded.rules.blocked)
        assertEquals(20, decoded.rules.limits["ig"])
        assertNull(RulesMessages.decode(encoded, ByteArray(32) { 9 }, parentId))
    }
}
