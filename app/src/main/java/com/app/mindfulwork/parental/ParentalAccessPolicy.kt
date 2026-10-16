package com.app.mindfulwork.parental

enum class RecoveryKind {
    Unlock,
    NewParent
}

enum class RecoveryOutcome {
    NewPin,
    UnlockChild,
    RePairChild
}

object ParentalAccessPolicy {
    fun parentalIsOn(mode: String, choiceDone: Boolean): Boolean =
        choiceDone && ParentalMode.fromStored(mode) != ParentalMode.Personal

    fun canLeaveToPersonal(
        hasPin: Boolean,
        hasRecovery: Boolean,
        pinMatches: Boolean,
        recoveryMatches: Boolean
    ): Boolean {
        if (!hasPin && !hasRecovery) return true
        return pinMatches || recoveryMatches
    }

    enum class ResetDecision {
        AllowIncludingParental,
        Blocked
    }

    fun resetDecision(parentalOn: Boolean, pinMatches: Boolean): ResetDecision {
        if (!parentalOn) return ResetDecision.AllowIncludingParental
        return if (pinMatches) ResetDecision.AllowIncludingParental else ResetDecision.Blocked
    }

    fun recoveryOutcome(mode: ParentalMode, kind: RecoveryKind): RecoveryOutcome =
        when (mode) {
            ParentalMode.Parent -> RecoveryOutcome.NewPin
            ParentalMode.Child -> if (kind == RecoveryKind.NewParent) {
                RecoveryOutcome.RePairChild
            } else {
                RecoveryOutcome.UnlockChild
            }
            ParentalMode.Personal -> RecoveryOutcome.NewPin
        }
}
