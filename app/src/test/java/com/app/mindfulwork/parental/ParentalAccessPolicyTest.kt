package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentalAccessPolicyTest {
    @Test
    fun leaveRequiresPinOrRecoveryWhenCredentialsExist() {
        assertFalse(
            ParentalAccessPolicy.canLeaveToPersonal(
                hasPin = true,
                hasRecovery = true,
                pinMatches = false,
                recoveryMatches = false
            )
        )
        assertTrue(
            ParentalAccessPolicy.canLeaveToPersonal(
                hasPin = true,
                hasRecovery = true,
                pinMatches = true,
                recoveryMatches = false
            )
        )
        assertTrue(
            ParentalAccessPolicy.canLeaveToPersonal(
                hasPin = true,
                hasRecovery = true,
                pinMatches = false,
                recoveryMatches = true
            )
        )
    }

    @Test
    fun leaveAllowedWithoutCredentialsDuringIncompleteSetup() {
        assertTrue(
            ParentalAccessPolicy.canLeaveToPersonal(
                hasPin = false,
                hasRecovery = false,
                pinMatches = false,
                recoveryMatches = false
            )
        )
    }

    @Test
    fun resetWithoutPinLeavesParentalUntouched() {
        assertEquals(
            ParentalAccessPolicy.ResetDecision.Blocked,
            ParentalAccessPolicy.resetDecision(parentalOn = true, pinMatches = false)
        )
        assertEquals(
            ParentalAccessPolicy.ResetDecision.AllowIncludingParental,
            ParentalAccessPolicy.resetDecision(parentalOn = true, pinMatches = true)
        )
        assertEquals(
            ParentalAccessPolicy.ResetDecision.AllowIncludingParental,
            ParentalAccessPolicy.resetDecision(parentalOn = false, pinMatches = false)
        )
    }

    @Test
    fun recoveryFromPinGateUnlocksChildWithoutRePair() {
        assertEquals(
            RecoveryOutcome.UnlockChild,
            ParentalAccessPolicy.recoveryOutcome(ParentalMode.Child, RecoveryKind.Unlock)
        )
        assertEquals(
            RecoveryOutcome.RePairChild,
            ParentalAccessPolicy.recoveryOutcome(ParentalMode.Child, RecoveryKind.NewParent)
        )
        assertEquals(
            RecoveryOutcome.NewPin,
            ParentalAccessPolicy.recoveryOutcome(ParentalMode.Parent, RecoveryKind.Unlock)
        )
        assertEquals(
            RecoveryOutcome.NewPin,
            ParentalAccessPolicy.recoveryOutcome(ParentalMode.Personal, RecoveryKind.Unlock)
        )
    }

    @Test
    fun parentalIsOnOnlyAfterANonPersonalChoice() {
        assertFalse(ParentalAccessPolicy.parentalIsOn("Personal", choiceDone = true))
        assertFalse(ParentalAccessPolicy.parentalIsOn("Parent", choiceDone = false))
        assertTrue(ParentalAccessPolicy.parentalIsOn("Parent", choiceDone = true))
        assertTrue(ParentalAccessPolicy.parentalIsOn("Child", choiceDone = true))
    }
}
