package com.example.data.backup

import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

enum class BackupErrorCode {
    NOT_A_BACKUP, INCOMPLETE, CORRUPT, NEWER_SCHEMA, PASSPHRASE_REQUIRED, WRONG_PASSPHRASE,
    INVALID_CONTENT, TOO_LARGE, APPLY_FAILED, IO
}

/** A failure the learner can read: [messageDe] is the sentence the UI shows verbatim. */
class BackupError(val code: BackupErrorCode, val messageDe: String) {
    companion object {
        fun of(code: BackupErrorCode): BackupError = BackupError(code, messageFor(code))

        fun messageFor(code: BackupErrorCode): String = when (code) {
            BackupErrorCode.NOT_A_BACKUP ->
                "Das ist keine Sonare-Sicherung. Wähle die Datei, die du mit „Sicherung exportieren“ gespeichert hast."
            BackupErrorCode.INCOMPLETE ->
                "Die Datei ist unvollständig, vermutlich wurde sie beim Kopieren abgeschnitten. Lade sie noch einmal herunter oder exportiere eine neue Sicherung. Es wurde nichts verändert."
            BackupErrorCode.CORRUPT ->
                "Die Datei ist beschädigt, die Prüfsumme stimmt nicht. Es wurde nichts verändert."
            BackupErrorCode.NEWER_SCHEMA ->
                "Diese Sicherung stammt aus einer neueren Version von Sonare. Aktualisiere die App und versuch es dann noch einmal. Es wurde nichts verändert."
            BackupErrorCode.PASSPHRASE_REQUIRED ->
                "Diese Sicherung ist mit einer Passphrase geschützt. Gib sie ein, um fortzufahren."
            BackupErrorCode.WRONG_PASSPHRASE ->
                "Die Passphrase stimmt nicht, oder die Datei wurde verändert. Es wurde nichts verändert."
            BackupErrorCode.INVALID_CONTENT ->
                "Der Inhalt der Sicherung ist unvollständig oder passt nicht zu dieser App-Version. Es wurde nichts verändert."
            BackupErrorCode.TOO_LARGE ->
                "Die Datei ist ungewöhnlich groß und wird nicht geöffnet. Es wurde nichts verändert."
            BackupErrorCode.APPLY_FAILED ->
                "Das Wiederherstellen hat nicht geklappt. Dein bisheriger Stand wurde zurückgesetzt."
            BackupErrorCode.IO ->
                "Beim Lesen oder Speichern der Datei hat etwas nicht geklappt. Es wurde nichts verändert."
        }
    }
}

sealed class BackupOutcome<out T> {
    class Ok<out T>(val value: T) : BackupOutcome<T>()
    class Fail(val error: BackupError) : BackupOutcome<Nothing>() {
        constructor(code: BackupErrorCode) : this(BackupError.of(code))
    }
}

/** What can be read from a file without the passphrase. Nothing here is learner content. */
data class BackupHeader(
    val schemaVersion: Int,
    val createdAtMs: Long,
    val appVersion: String,
    val roomVersion: Int,
    val deviceLabel: String,
    val encrypted: Boolean
)

class OpenedBackup(val header: BackupHeader, val payload: BackupPayload)

/** Facts the writer stamps into the header. */
data class BackupMeta(val createdAtMs: Long, val appVersion: String, val roomVersion: Int, val deviceLabel: String)

/**
 * The envelope: a single JSON document, so the file is always valid UTF-8 text and can be inspected.
 *
 *   header (clear)  format, schemaVersion, createdAt, appVersion, roomVersion, deviceLabel, encryption
 *   payload         Base64 of gzip(JSON) - or of AES-GCM(gzip(JSON)) when a passphrase is set
 *   sha256          hex digest of the stored payload bytes (detects truncation and bit rot)
 *
 * With a passphrase the header fields schemaVersion/createdAt/roomVersion are also bound into the GCM
 * tag as associated data, so editing them makes the file fail to open.
 */
object SonareBackupFormat {

    fun seal(
        payload: BackupPayload,
        meta: BackupMeta,
        passphrase: String?,
        random: SecureRandom = SecureRandom(),
        iterations: Int = BackupCrypto.ITERATIONS_DEFAULT
    ): ByteArray {
        val plain = gzip(payload.toJson().toString().toByteArray(Charsets.UTF_8))
        val stored: ByteArray
        var encryptionJson = "null"
        if (passphrase.isNullOrEmpty()) {
            stored = plain
        } else {
            val salt = ByteArray(BackupCrypto.SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(BackupCrypto.IV_BYTES).also { random.nextBytes(it) }
            encryptionJson = "{\n    \"cipher\": \"AES-256-GCM\",\n    \"kdf\": \"PBKDF2-HMAC-SHA256\",\n" +
                "    \"iterations\": $iterations,\n    \"salt\": \"${BackupBase64.encode(salt)}\",\n" +
                "    \"iv\": \"${BackupBase64.encode(iv)}\"\n  }"
            stored = BackupCrypto.encrypt(plain, passphrase, salt, iv, iterations, aad(BackupScope.SCHEMA_VERSION, meta.createdAtMs, meta.roomVersion))
        }
        // Written by hand, in this order, on purpose: the readable header always comes first and the
        // bulky payload last, so a file cut off in transit is still recognisably ours (INCOMPLETE)
        // instead of looking like a stranger's file, whatever JSON library orders keys how.
        val text = "{\n" +
            "  \"format\": ${JSONObject.quote(BackupScope.FORMAT)},\n" +
            "  \"schemaVersion\": ${BackupScope.SCHEMA_VERSION},\n" +
            "  \"createdAt\": ${meta.createdAtMs},\n" +
            "  \"appVersion\": ${JSONObject.quote(meta.appVersion)},\n" +
            "  \"roomVersion\": ${meta.roomVersion},\n" +
            "  \"deviceLabel\": ${JSONObject.quote(meta.deviceLabel)},\n" +
            "  \"encryption\": $encryptionJson,\n" +
            "  \"payloadEncoding\": \"gzip+json\",\n" +
            "  \"sha256\": \"${BackupCrypto.sha256Hex(stored)}\",\n" +
            "  \"payload\": ${JSONObject.quote(BackupBase64.encode(stored))}\n" +
            "}\n"
        return text.toByteArray(Charsets.UTF_8)
    }

    /**
     * Reads the header only. [currentRoomVersion] lets the caller refuse a file written by a newer
     * database schema before any passphrase prompt.
     */
    fun inspect(bytes: ByteArray, currentRoomVersion: Int = Int.MAX_VALUE): BackupOutcome<BackupHeader> =
        when (val parsed = parseEnvelope(bytes, currentRoomVersion)) {
            is BackupOutcome.Fail -> parsed
            is BackupOutcome.Ok -> BackupOutcome.Ok(parsed.value.header)
        }

    fun open(bytes: ByteArray, passphrase: String?, currentRoomVersion: Int): BackupOutcome<OpenedBackup> {
        val env = when (val parsed = parseEnvelope(bytes, currentRoomVersion)) {
            is BackupOutcome.Fail -> return parsed
            is BackupOutcome.Ok -> parsed.value
        }
        val stored = try {
            BackupBase64.decode(env.payloadB64)
        } catch (_: IllegalArgumentException) {
            return BackupOutcome.Fail(BackupErrorCode.CORRUPT)
        }
        if (!BackupCrypto.sha256Hex(stored).equals(env.sha256, ignoreCase = true)) {
            return BackupOutcome.Fail(BackupErrorCode.CORRUPT)
        }
        val compressed = if (env.header.encrypted) {
            if (passphrase.isNullOrEmpty()) return BackupOutcome.Fail(BackupErrorCode.PASSPHRASE_REQUIRED)
            val enc = env.encryption ?: return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
            try {
                BackupCrypto.decrypt(
                    stored, passphrase, enc.salt, enc.iv, enc.iterations,
                    aad(env.header.schemaVersion, env.header.createdAtMs, env.header.roomVersion)
                )
            } catch (_: GeneralSecurityException) {
                return BackupOutcome.Fail(BackupErrorCode.WRONG_PASSPHRASE)
            }
        } else {
            stored
        }
        val json = try {
            gunzip(compressed, BackupScope.MAX_UNCOMPRESSED_BYTES)
        } catch (_: TooLargeException) {
            return BackupOutcome.Fail(BackupErrorCode.TOO_LARGE)
        } catch (_: IOException) {
            return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
        }
        val payload = try {
            BackupPayload.fromJson(JSONObject(String(json, Charsets.UTF_8))).also {
                it.validateComplete(env.header.roomVersion, currentRoomVersion)
            }
        } catch (_: IllegalArgumentException) {
            return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
        } catch (_: JSONException) {
            return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
        }
        return BackupOutcome.Ok(OpenedBackup(env.header, payload))
    }

    // ---- internals ----------------------------------------------------------------------------

    private class Encryption(val iterations: Int, val salt: ByteArray, val iv: ByteArray)

    private class Envelope(
        val header: BackupHeader,
        val encryption: Encryption?,
        val payloadB64: String,
        val sha256: String
    )

    private class TooLargeException : IOException()

    private fun aad(schemaVersion: Int, createdAtMs: Long, roomVersion: Int): ByteArray =
        "${BackupScope.FORMAT}|$schemaVersion|$createdAtMs|$roomVersion".toByteArray(Charsets.UTF_8)

    private fun parseEnvelope(bytes: ByteArray, currentRoomVersion: Int): BackupOutcome<Envelope> {
        if (bytes.size > BackupScope.MAX_BACKUP_FILE_BYTES) return BackupOutcome.Fail(BackupErrorCode.TOO_LARGE)
        val text = String(bytes, Charsets.UTF_8)
        val root = try {
            JSONObject(text)
        } catch (_: JSONException) {
            // A cut-off Sonare file still starts with its own format marker; anything else is a stranger.
            return BackupOutcome.Fail(
                if (text.contains("\"${BackupScope.FORMAT}\"")) BackupErrorCode.INCOMPLETE else BackupErrorCode.NOT_A_BACKUP
            )
        }
        if (root.optString("format") != BackupScope.FORMAT) return BackupOutcome.Fail(BackupErrorCode.NOT_A_BACKUP)
        val schema = root.optInt("schemaVersion", -1)
        if (schema < 1) return BackupOutcome.Fail(BackupErrorCode.NOT_A_BACKUP)
        if (schema > BackupScope.SCHEMA_VERSION) return BackupOutcome.Fail(BackupErrorCode.NEWER_SCHEMA)
        val roomVersion = root.optInt("roomVersion", -1)
        if (roomVersion < 1) return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
        if (roomVersion > currentRoomVersion) return BackupOutcome.Fail(BackupErrorCode.NEWER_SCHEMA)
        if (!root.has("payload") || !root.has("sha256") || !root.has("createdAt")) {
            return BackupOutcome.Fail(BackupErrorCode.INCOMPLETE)
        }
        val encJson = root.optJSONObject("encryption")
        val encryption = if (encJson == null) {
            null
        } else {
            try {
                val iterations = encJson.getInt("iterations")
                val salt = BackupBase64.decode(encJson.getString("salt"))
                val iv = BackupBase64.decode(encJson.getString("iv"))
                if (iterations !in 1..BackupCrypto.ITERATIONS_MAX ||
                    salt.size != BackupCrypto.SALT_BYTES || iv.size != BackupCrypto.IV_BYTES
                ) {
                    return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
                }
                Encryption(iterations, salt, iv)
            } catch (_: JSONException) {
                return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
            } catch (_: IllegalArgumentException) {
                return BackupOutcome.Fail(BackupErrorCode.INVALID_CONTENT)
            }
        }
        val header = BackupHeader(
            schemaVersion = schema,
            createdAtMs = root.optLong("createdAt", 0L),
            appVersion = root.optString("appVersion", ""),
            roomVersion = roomVersion,
            deviceLabel = root.optString("deviceLabel", ""),
            encrypted = encryption != null
        )
        return BackupOutcome.Ok(Envelope(header, encryption, root.optString("payload"), root.optString("sha256")))
    }

    private fun gzip(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(data) }
        return out.toByteArray()
    }

    private fun gunzip(data: ByteArray, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(data)).use { input ->
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > maxBytes) throw TooLargeException()
                out.write(buffer, 0, n)
            }
        }
        return out.toByteArray()
    }
}
