package com.app.mindfulwork.parental

import android.content.Context
import com.app.mindfulwork.data.SettingsRepository
import kotlinx.coroutines.flow.first

class ParentalRepository(
    context: Context,
    private val settings: SettingsRepository,
    private val secrets: ParentalSecretsStore = ParentalSecretsStore(context)
) {
    suspend fun chooseMode(mode: ParentalMode) {
        val deviceId = settings.settingsDeviceId().ifBlank { PairingMessages.newDeviceId() }
        settings.setParentalMode(mode, choiceDone = true, deviceId = deviceId)
    }

    fun hasPin(): Boolean = secrets.read()?.hasPin == true

    fun recoveryPlaintext(): String? = secrets.read()?.recoveryPlain

    fun verifyPin(pin: String): Boolean {
        val record = secrets.read()?.pinRecord() ?: return false
        return PinHasher.matches(pin, record)
    }

    fun verifyRecovery(code: String): Boolean {
        val record = secrets.read()?.recoveryRecord() ?: return false
        return RecoveryCodes.matches(code, record)
    }

    suspend fun setPin(pin: String) {
        require(PinHasher.isValidPin(pin))
        val record = PinHasher.hash(pin)
        secrets.update {
            it.copy(pinSalt = record.salt, pinHash = record.hash)
        }
        settings.setParentalPinSet(true)
    }

    suspend fun replacePin(pin: String) = setPin(pin)

    suspend fun ensureRecoveryCode(): String {
        val current = secrets.read()
        current?.recoveryPlain?.let { return it }
        val code = RecoveryCodes.generate()
        val record = RecoveryCodes.hash(code)
        secrets.update {
            it.copy(
                recoverySalt = record.salt,
                recoveryHash = record.hash,
                recoveryPlain = code
            )
        }
        return code
    }

    suspend fun acknowledgeRecovery() {
        secrets.update { it.copy(recoveryPlain = null) }
        settings.setParentalRecoveryShown(true)
    }

    suspend fun pairingOfferPayload(): String {
        val stored = secrets.read() ?: StoredSecrets()
        val pin = stored.pinRecord() ?: error("PIN required before pairing")
        val recovery = stored.recoveryRecord() ?: error("Recovery required before pairing")
        val alreadyPaired = settings.settings.first().parentalPaired
        val secret = PairingMessages.secretForOffer(stored.sharedSecret, alreadyPaired)
        if (alreadyPaired || stored.sharedSecret?.contentEquals(secret) != true) {
            secrets.update {
                it.copy(sharedSecret = secret, peerPublicKey = null, usedEmergency = "")
            }
        }
        if (alreadyPaired) {
            settings.setParentalPaired(false)
            settings.setParentalPeerId("")
        }
        val parentId = settings.requireDeviceId()
        val offer = PairOffer(
            parentId = parentId,
            secret = secret,
            publicKey = secrets.parentPublicEncoded(),
            pinSalt = pin.salt,
            pinHash = pin.hash,
            recoverySalt = recovery.salt,
            recoveryHash = recovery.hash
        )
        return PairingMessages.encodeOffer(offer)
    }

    suspend fun applyOfferFromParent(raw: String): Result<Unit> {
        val offer = PairingMessages.decodeOffer(raw) ?: return Result.failure(IllegalArgumentException("That code is not a pairing QR."))
        val childId = settings.settingsDeviceId().ifBlank { PairingMessages.newDeviceId() }
        secrets.write(
            StoredSecrets(
                pinSalt = offer.pinSalt,
                pinHash = offer.pinHash,
                recoverySalt = offer.recoverySalt,
                recoveryHash = offer.recoveryHash,
                sharedSecret = offer.secret,
                peerPublicKey = offer.publicKey
            )
        )
        settings.setParentalPeer(
            deviceId = childId,
            peerId = offer.parentId,
            paired = false,
            pinSet = true,
            recoveryShown = true
        )
        return Result.success(Unit)
    }

    suspend fun pairingAckPayload(): String {
        val stored = secrets.read() ?: error("Not paired")
        val secret = stored.sharedSecret ?: error("Missing secret")
        val childId = settings.requireDeviceId()
        val parentId = settings.peerId()
        require(parentId.isNotBlank())
        val ack = PairAck(
            childId = childId,
            parentId = parentId,
            mac = PairingMessages.ackMac(secret, childId, parentId)
        )
        return PairingMessages.encodeAck(ack)
    }

    suspend fun applyAckFromChild(raw: String): Result<Unit> {
        val ack = PairingMessages.decodeAck(raw) ?: return Result.failure(IllegalArgumentException("That code is not a confirmation QR."))
        val secret = secrets.read()?.sharedSecret ?: return Result.failure(IllegalStateException("Start pairing from this phone first."))
        val parentId = settings.requireDeviceId()
        if (!PairingMessages.verifyAck(secret, parentId, ack)) {
            return Result.failure(IllegalArgumentException("That confirmation does not match."))
        }
        secrets.update { it.copy() }
        settings.setParentalPeer(
            deviceId = parentId,
            peerId = ack.childId,
            paired = true,
            pinSet = true,
            recoveryShown = true
        )
        return Result.success(Unit)
    }

    suspend fun markChildPaired() {
        settings.setParentalPaired(true)
    }

    suspend fun repairWipeSecret() {
        secrets.update { it.copy(sharedSecret = PairingMessages.newSecret(), peerPublicKey = null) }
        settings.setParentalPaired(false)
        settings.setParentalPeerId("")
    }

    suspend fun wipe() {
        secrets.wipe()
        settings.clearParental()
    }

    fun hasRecovery(): Boolean = secrets.read()?.hasRecovery == true

    fun canLeaveToPersonal(pin: String?, recovery: String?): Boolean {
        val stored = secrets.read()
        return ParentalAccessPolicy.canLeaveToPersonal(
            hasPin = stored?.hasPin == true,
            hasRecovery = stored?.hasRecovery == true,
            pinMatches = !pin.isNullOrBlank() && verifyPin(pin),
            recoveryMatches = !recovery.isNullOrBlank() && verifyRecovery(recovery)
        )
    }

    suspend fun leaveToPersonal(pin: String?, recovery: String?): Boolean {
        if (!canLeaveToPersonal(pin, recovery)) return false
        wipe()
        return true
    }

    suspend fun saveRules(rules: ParentalRules) {
        settings.setParentalRulesJson(rules.toJson())
    }

    suspend fun rulesQr(): String {
        val secret = secrets.read()?.sharedSecret ?: error("Pair a child phone first.")
        val parentId = settings.requireDeviceId()
        val json = settings.settings.first().parentalRulesJson
        return RulesMessages.encode(parentId, ParentalRules.fromJson(json), secret)
    }

    suspend fun applyRulesQr(raw: String): Result<Unit> {
        val secret = secrets.read()?.sharedSecret
            ?: return Result.failure(IllegalStateException("Pair with a parent first."))
        val expectedParent = settings.peerId().ifBlank { null }
        val payload = RulesMessages.decode(raw, secret, expectedParent)
            ?: return Result.failure(IllegalArgumentException("That QR is not rules from the paired parent."))
        settings.setParentalRulesJson(payload.rules.toJson())
        return Result.success(Unit)
    }

    fun emergencyCode(durationMin: Int, nowEpochMs: Long = System.currentTimeMillis()): String {
        val secret = secrets.read()?.sharedSecret ?: error("Pair first")
        require(durationMin in EmergencyCodes.DURATIONS)
        return EmergencyCodes.generate(secret, nowEpochMs, durationMin)
    }

    suspend fun redeemEmergencyCode(entered: String, nowEpochMs: Long = System.currentTimeMillis()): Result<Int> {
        val settingsNow = settings.settings.first()
        if (EmergencyCodes.isLockedOut(settingsNow.parentalCodeLockUntil, nowEpochMs)) {
            return Result.failure(IllegalStateException("Wait 15 minutes after 5 wrong tries."))
        }
        val stored = secrets.read()
        val secret = stored?.sharedSecret
            ?: return Result.failure(IllegalStateException("Pair with a parent first."))
        val match = EmergencyCodes.verify(secret, nowEpochMs, entered, stored.usedEmergencyKeys)
        if (match == null) {
            val (fails, lockUntil) = EmergencyCodes.afterFailedTry(settingsNow.parentalCodeFails, nowEpochMs)
            settings.setParentalCodeTries(fails, lockUntil)
            val left = EmergencyCodes.triesLeft(fails)
            val message = if (left == 0) {
                "5 wrong tries. Wait 15 minutes."
            } else {
                "That code did not work. $left tries left."
            }
            return Result.failure(IllegalArgumentException(message))
        }
        val used = (stored.usedEmergencyKeys + match.key).joinToString("\n")
        secrets.update { it.copy(usedEmergency = used) }
        settings.setParentalCodeTries(0, 0L)
        val until = nowEpochMs + match.durationMin * 60_000L
        settings.setParentalEmergencyUntil(until)
        return Result.success(match.durationMin)
    }
}
