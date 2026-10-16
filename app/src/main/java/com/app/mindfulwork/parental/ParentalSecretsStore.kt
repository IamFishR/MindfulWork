package com.app.mindfulwork.parental

import android.content.Context
import org.json.JSONObject
import java.io.File

class ParentalSecretsStore(
    context: Context,
    private val crypto: ParentalCrypto = ParentalCrypto()
) {
    private val file = File(context.noBackupFilesDir, FILE)

    @Synchronized
    fun read(): StoredSecrets? {
        if (!file.isFile) return null
        val blob = file.readBytes()
        if (blob.isEmpty()) return null
        val json = String(crypto.decrypt(blob), Charsets.UTF_8)
        return StoredSecrets.fromJson(JSONObject(json))
    }

    @Synchronized
    fun write(secrets: StoredSecrets) {
        file.parentFile?.mkdirs()
        val bytes = secrets.toJson().toString().toByteArray(Charsets.UTF_8)
        file.writeBytes(crypto.encrypt(bytes))
    }

    @Synchronized
    fun update(transform: (StoredSecrets) -> StoredSecrets) {
        write(transform(read() ?: StoredSecrets()))
    }

    @Synchronized
    fun wipe() {
        if (file.exists()) file.delete()
        crypto.wipe()
    }

    fun parentPublicEncoded(): ByteArray = crypto.parentPublicKey().encoded

    companion object {
        private const val FILE = "parental.secrets"
    }
}

data class StoredSecrets(
    val pinSalt: ByteArray? = null,
    val pinHash: ByteArray? = null,
    val recoverySalt: ByteArray? = null,
    val recoveryHash: ByteArray? = null,
    val recoveryPlain: String? = null,
    val sharedSecret: ByteArray? = null,
    val peerPublicKey: ByteArray? = null,
    val lastTotpStep: Long = -1L,
    val usedEmergency: String = ""
) {
    val hasPin: Boolean get() = pinSalt != null && pinHash != null
    val hasRecovery: Boolean get() = recoverySalt != null && recoveryHash != null
    val hasSecret: Boolean get() = sharedSecret != null && sharedSecret.size == PairingMessages.SECRET_BYTES
    val usedEmergencyKeys: Set<String>
        get() = usedEmergency.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun pinRecord(): PinRecord? {
        val salt = pinSalt ?: return null
        val hash = pinHash ?: return null
        return PinRecord(salt, hash)
    }

    fun recoveryRecord(): PinRecord? {
        val salt = recoverySalt ?: return null
        val hash = recoveryHash ?: return null
        return PinRecord(salt, hash)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("pinSalt", pinSalt?.let(PairingMessages::b64) ?: "")
        put("pinHash", pinHash?.let(PairingMessages::b64) ?: "")
        put("recoverySalt", recoverySalt?.let(PairingMessages::b64) ?: "")
        put("recoveryHash", recoveryHash?.let(PairingMessages::b64) ?: "")
        put("recoveryPlain", recoveryPlain ?: "")
        put("sharedSecret", sharedSecret?.let(PairingMessages::b64) ?: "")
        put("peerPublicKey", peerPublicKey?.let(PairingMessages::b64) ?: "")
        put("lastTotpStep", lastTotpStep)
        put("usedEmergency", usedEmergency)
    }

    companion object {
        fun fromJson(json: JSONObject): StoredSecrets = StoredSecrets(
            pinSalt = json.optString("pinSalt").emptyToNull()?.let(PairingMessages::unb64),
            pinHash = json.optString("pinHash").emptyToNull()?.let(PairingMessages::unb64),
            recoverySalt = json.optString("recoverySalt").emptyToNull()?.let(PairingMessages::unb64),
            recoveryHash = json.optString("recoveryHash").emptyToNull()?.let(PairingMessages::unb64),
            recoveryPlain = json.optString("recoveryPlain").ifBlank { null },
            sharedSecret = json.optString("sharedSecret").emptyToNull()?.let(PairingMessages::unb64),
            peerPublicKey = json.optString("peerPublicKey").emptyToNull()?.let(PairingMessages::unb64),
            lastTotpStep = json.optLong("lastTotpStep", -1L),
            usedEmergency = json.optString("usedEmergency")
        )

        private fun String.emptyToNull(): String? = ifBlank { null }
    }
}
