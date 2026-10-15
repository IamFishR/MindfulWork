package com.app.mindfulwork.parental

import android.content.Context
import com.app.mindfulwork.data.SettingsRepository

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
        val secret = stored.sharedSecret ?: PairingMessages.newSecret().also { fresh ->
            secrets.update { it.copy(sharedSecret = fresh) }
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
}
