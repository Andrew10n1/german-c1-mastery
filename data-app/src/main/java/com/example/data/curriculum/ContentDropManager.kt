package com.example.data.curriculum

import com.example.data.json.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Premium content drops: new curriculum modules ship as JSON packs on a web
 * host, discovered through a versioned manifest — no app update required.
 *
 * Contract: the host serves a manifest listing packs with a SHA-256 each.
 * Every downloaded byte is checksum-verified before it touches disk, packs are
 * installed atomically (temp file + rename) and a pack only replaces a
 * previously installed one of the same id if its checksum changed. Loaders can
 * then prefer an installed drop over the bundled asset.
 *
 * Free-tier packs are allowed (`premium = false`); gating of premium packs is
 * the caller's concern (the session builder), not the manager's.
 */
object ContentDropManager {

    const val SUPPORTED_MANIFEST_VERSION = 1
    const val DROP_DIR = "content-drops"
    const val INSTALLED_MANIFEST = "installed-manifest.json"

    data class Pack(
        val id: String,
        val file: String,
        val sha256: String,
        val premium: Boolean
    )

    data class Manifest(val version: Int, val packs: List<Pack>)

    sealed class InstallResult {
        data class Success(val installed: List<String>, val skipped: List<String>) : InstallResult()
        data class Error(val reason: String) : InstallResult()
    }

    fun parseManifest(json: String): Manifest? = runCatching {
        val root = JSONObject(json)
        val version = root.getInt("version")
        if (version > SUPPORTED_MANIFEST_VERSION) return null
        val packs = root.getJSONArray("packs")
        Manifest(version, packs.map { p ->
            val o = p as JSONObject
            Pack(
                id = o.getString("id"),
                file = o.getString("file"),
                sha256 = o.getString("sha256").lowercase(),
                premium = o.optBoolean("premium", false)
            )
        })
    }.getOrNull()

    /**
     * Fetches the manifest, downloads every pack, verifies each checksum and
     * installs into [dir]. [fetch] is the transport seam (tests inject a map);
     * the default does a plain HTTPS GET.
     *
     * D20 (29 Nov 2026): installing a pack used to replace the working pack
     * with no backup, and a failed installed-manifest write was silent (the
     * next sync just re-downloaded everything). Now each replaced pack is
     * first copied to `<name>.bak`; if the manifest write fails, the fresh
     * installs are deleted and the backed-up packs are restored, and sync()
     * returns Error instead of a Success that never landed on disk. Note:
     * sync() still has no production caller — wiring it to a real call site
     * is app-level work, not done here.
     */
    fun sync(
        manifestUrl: String,
        dir: File,
        fetch: (String) -> ByteArray? = ::httpGet
    ): InstallResult {
        val manifest = parseManifest(fetch(manifestUrl)?.decodeToString() ?: "")
            ?: return InstallResult.Error("Manifest nicht lesbar oder Version zu neu")
        dir.mkdirs()
        val installedManifest = File(dir, INSTALLED_MANIFEST)
        val installedBefore = installedManifest.takeIf { it.exists() }
            ?.let { runCatching { parseInstalled(it.readText()) }.getOrNull() } ?: emptyMap()

        val installed = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        // Rollback state for this sync: packs replaced (previous file kept
        // as .bak) and packs freshly installed (no previous file to restore).
        val replacedBackups = mutableListOf<Pair<File, File>>()
        val freshlyInstalled = mutableListOf<File>()
        for (pack in manifest.packs) {
            val packUrl = resolveAgainst(manifestUrl, pack.file)
            val body = fetch(packUrl) ?: continue
            if (!sha256(body).equals(pack.sha256, ignoreCase = true)) continue
            if (!isValidPackBody(body)) continue
            val target = File(dir, sanitized(pack.file))
            if (target.exists() && installedBefore[pack.id] == pack.sha256) {
                skipped += pack.id
                continue
            }
            val tmp = File(dir, "${target.name}.tmp")
            val backup = File(dir, "${target.name}.bak")
            val hadPrevious = target.exists()
            val ok = runCatching {
                if (hadPrevious) target.copyTo(backup, overwrite = true)
                tmp.writeBytes(body)
                tmp.renameTo(target)
            }.getOrDefault(false)
            if (!ok) {
                // The target is untouched when the install never completed;
                // drop the temp file and any partial backup and move on.
                tmp.delete()
                backup.delete()
                continue
            }
            if (hadPrevious) replacedBackups += target to backup else freshlyInstalled += target
            installed += pack.id
        }
        if (installed.isNotEmpty()) {
            // Bug sweep 8 Dec 2026: only packs that actually landed are recorded. Recording every pack
            // of the manifest marked a pack that failed its checksum or fetch as installed, so a
            // stale copy on disk was never re-downloaded.
            if (!writeInstalledManifest(installedManifest, installedBefore, manifest.packs.filter { it.id in installed })) {
                // The manifest never landed: roll the directory back to the
                // state the old manifest describes and say so.
                freshlyInstalled.forEach { it.delete() }
                replacedBackups.forEach { (target, backup) ->
                    if (backup.exists()) {
                        target.delete()
                        backup.renameTo(target)
                    }
                }
                return InstallResult.Error("Installiertes Manifest konnte nicht geschrieben werden; installierte Packs zurückgesetzt")
            }
            // Manifest durable: the backups have served their purpose.
            replacedBackups.forEach { (_, backup) -> backup.delete() }
        }
        return InstallResult.Success(installed, skipped)
    }

    /** Resolves a pack's file reference against the manifest URL (relative or absolute). */
    fun resolveAgainst(manifestUrl: String, fileRef: String): String {
        if (fileRef.startsWith("http://") || fileRef.startsWith("https://")) return fileRef
        val base = manifestUrl.substringBeforeLast('/')
        return "$base/$fileRef"
    }

    /** Pack files ready for loaders to prefer over bundled assets. */
    fun installedPacks(dir: File): List<File> =
        dir.listFiles { f -> f.isFile && f.extension == "json" && f.name != INSTALLED_MANIFEST }
            ?.sortedBy { it.name } ?: emptyList()

    fun readInstalledManifest(dir: File): Map<String, String> {
        val f = File(dir, INSTALLED_MANIFEST)
        return if (f.exists()) runCatching { parseInstalled(f.readText()) }.getOrDefault(emptyMap()) else emptyMap()
    }

    // D20 (29 Nov 2026): the renameTo result was ignored, so a failed
    // manifest write silently left the next sync re-downloading everything.
    // Returns false when the manifest did not land on disk.
    private fun writeInstalledManifest(target: File, before: Map<String, String>, packs: List<Pack>): Boolean {
        val merged = before + packs.associate { it.id to it.sha256 }
        val json = JSONObject().apply {
            put("version", SUPPORTED_MANIFEST_VERSION)
            put("packs", JSONObject().apply { merged.forEach { (id, sha) -> put(id, sha) } })
        }
        val tmp = File(target.parentFile, "${target.name}.tmp")
        return runCatching {
            tmp.writeText(json.toString())
            tmp.renameTo(target)
        }.getOrDefault(false).also { if (!it) tmp.delete() }
    }

    private fun parseInstalled(json: String): Map<String, String> {
        val packs = JSONObject(json).getJSONObject("packs")
        return packs.keys().asSequence().associateWith { packs.getString(it) }
    }

    /** A pack must parse as JSON and not be trivially small or oversized. */
    fun isValidPackBody(body: ByteArray): Boolean {
        if (body.size !in 128..(20 * 1024 * 1024)) return false
        return runCatching { JSONObject(body.decodeToString()) }.map { true }
            .recoverCatching { JSONArray(body.decodeToString()) != null }
            .getOrDefault(false)
    }

    fun sanitized(fileName: String): String =
        fileName.substringAfterLast('/').substringAfterLast('\\').replace(Regex("[^A-Za-z0-9._-]"), "_")

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun httpGet(url: String): ByteArray? = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("Accept", "application/json")
        try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
