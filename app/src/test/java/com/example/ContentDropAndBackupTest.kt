package com.example

import com.example.data.backup.BackupMerge
import com.example.data.curriculum.ContentDropManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class ContentDropManagerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun sha(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun manifest_parses_and_rejects_newer_version() {
        val ok = ContentDropManager.parseManifest("""{"version":1,"packs":[{"id":"p1","file":"p1.json","sha256":"ab","premium":true}]}""")
        assertNotNull(ok)
        assertEquals(1, ok!!.packs.size)
        assertTrue(ok.packs[0].premium)

        val future = ContentDropManager.parseManifest("""{"version":99,"packs":[]}""")
        assertNull(future)
    }

    @Test
    fun sync_verifies_checksum_and_installs_atomically() {
        val dir = tmp.newFolder("drops")
        val packBody = """{"module":"wissenschaft","lessons":["Der Peer-Review-Prozess strukturiert wissenschaftliches Publizieren in C1-Texten"],"version":1,"extra":"padding to exceed the minimum plausible pack size for validation"}""".toByteArray()
        val manifest = """
            {"version":1,"packs":[{"id":"wissenschaft","file":"wissenschaft.json","sha256":"${sha(packBody)}","premium":true}]}
        """.trimIndent()
        val map = mapOf(
            "https://cdn.example/manifest.json" to manifest.toByteArray(),
            "https://cdn.example/wissenschaft.json" to packBody
        )
        val result = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { map[it] }
        assertTrue(result is ContentDropManager.InstallResult.Success)
        result as ContentDropManager.InstallResult.Success
        assertEquals(listOf("wissenschaft"), result.installed)
        assertEquals(1, ContentDropManager.installedPacks(dir).size)
        // No temp residue.
        assertFalse(File(dir, "wissenschaft.json.tmp").exists())
    }

    @Test
    fun sync_rejects_tampered_body() {
        val dir = tmp.newFolder("drops2")
        val manifest = """
            {"version":1,"packs":[{"id":"x","file":"x.json","sha256":"${sha("real".toByteArray())}"}]}
        """.trimIndent()
        val map = mapOf(
            "https://cdn.example/manifest.json" to manifest.toByteArray(),
            "https://cdn.example/x.json" to "tampered".toByteArray()
        )
        val result = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { map[it] }
        assertTrue(result is ContentDropManager.InstallResult.Success)
        assertTrue(ContentDropManager.installedPacks(dir).isEmpty())
    }

    @Test
    fun sync_skips_unchanged_pack_on_second_run() {
        val dir = tmp.newFolder("drops3")
        val packBody = """{"module":"politik","lessons":["Meinungsbeiträge argumentsstrasieren politische Positionen in Feuilleton und Kommentar"],"version":1,"note":"padding so the body passes the realistic minimum pack size check"}""".toByteArray()
        val manifest = """
            {"version":1,"packs":[{"id":"politik","file":"politik.json","sha256":"${sha(packBody)}"}]}
        """.trimIndent()
        val map = mapOf(
            "https://cdn.example/manifest.json" to manifest.toByteArray(),
            "https://cdn.example/politik.json" to packBody
        )
        val first = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { map[it] } as ContentDropManager.InstallResult.Success
        assertEquals(listOf("politik"), first.installed)
        val second = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { map[it] } as ContentDropManager.InstallResult.Success
        assertEquals(emptyList<String>(), second.installed)
        assertEquals(listOf("politik"), second.skipped)
    }

    @Test
    fun sync_does_not_record_a_pack_that_failed_verification_as_installed() {
        // Bug sweep 8 Dec 2026: the installed manifest used to list every pack of the remote
        // manifest, so a pack whose body failed its checksum (while another pack installed)
        // was never retried once the old copy sat on disk.
        val dir = tmp.newFolder("drops5")
        fun body(tag: String) = """{"module":"$tag","lessons":["Text mit genug Länge für $tag, damit die Mindestgröße sicher erreicht wird."],"version":1,"note":"padding so the body passes the realistic minimum pack size check of one hundred twenty eight bytes"}""".toByteArray()
        val mV1 = body("m1"); val mV2 = body("m2"); val n = body("n")
        fun manifest(mSha: String) =
            """{"version":1,"packs":[{"id":"m","file":"m.json","sha256":"$mSha"},{"id":"n","file":"n.json","sha256":"${sha(n)}"}]}"""
        val url = "https://cdn.example/manifest.json"
        val first = mapOf(url to manifest(sha(mV1)).toByteArray(), "https://cdn.example/m.json" to mV1, "https://cdn.example/n.json" to n)
        ContentDropManager.sync(url, dir) { first[it] }
        // m is republished as v2, but the download is corrupt; n is unchanged.
        val bad = mapOf(url to manifest(sha(mV2)).toByteArray(), "https://cdn.example/m.json" to "tampered".toByteArray(), "https://cdn.example/n.json" to n)
        ContentDropManager.sync(url, dir) { bad[it] }
        // Next sync delivers the good v2: it must be installed, not skipped as "unchanged".
        val good = mapOf(url to manifest(sha(mV2)).toByteArray(), "https://cdn.example/m.json" to mV2, "https://cdn.example/n.json" to n)
        val third = ContentDropManager.sync(url, dir) { good[it] } as ContentDropManager.InstallResult.Success
        assertEquals(listOf("m"), third.installed)
        assertEquals(String(mV2), File(dir, "m.json").readText())
    }

    @Test
    fun sync_rolls_back_replaced_pack_when_manifest_write_fails() {
        // D20 (29 Nov 2026): a pack that replaces the working pack must be
        // restorable when the installed-manifest write fails, and the failure
        // must be reported instead of a Success that never landed on disk.
        val dir = tmp.newFolder("drops4")
        val oldBody = """{"module":"m","lessons":["Alte Version mit genug Text um die Mindestgröße zu erreichen, wirklich."],"version":1,"note":"padding so the body passes the realistic minimum pack size check of one hundred twenty eight bytes"}""".toByteArray()
        val newBody = """{"module":"m","lessons":["Neue Version mit genug Text um die Mindestgröße zu erreichen, wirklich."],"version":2,"note":"padding so the body passes the realistic minimum pack size check of one hundred twenty eight bytes"}""".toByteArray()
        val oldManifest = """{"version":1,"packs":[{"id":"m","file":"m.json","sha256":"${sha(oldBody)}"}]}"""
        val newManifest = """{"version":1,"packs":[{"id":"m","file":"m.json","sha256":"${sha(newBody)}"}]}"""
        val firstMap = mapOf(
            "https://cdn.example/manifest.json" to oldManifest.toByteArray(),
            "https://cdn.example/m.json" to oldBody
        )
        val first = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { firstMap[it] } as ContentDropManager.InstallResult.Success
        assertEquals(listOf("m"), first.installed)
        assertEquals(String(oldBody), File(dir, "m.json").readText())
        // Break the manifest write: replace the manifest file with a
        // directory, so the temp-file rename cannot land.
        assertTrue(File(dir, ContentDropManager.INSTALLED_MANIFEST).delete())
        assertTrue(File(dir, ContentDropManager.INSTALLED_MANIFEST).mkdir())
        val secondMap = mapOf(
            "https://cdn.example/manifest.json" to newManifest.toByteArray(),
            "https://cdn.example/m.json" to newBody
        )
        val second = ContentDropManager.sync("https://cdn.example/manifest.json", dir) { secondMap[it] }
        assertTrue(second is ContentDropManager.InstallResult.Error)
        // The working pack is back, byte for byte; no backup residue.
        assertEquals(String(oldBody), File(dir, "m.json").readText())
        assertFalse(File(dir, "m.json.bak").exists())
        assertFalse(File(dir, "m.json.tmp").exists())
    }

    @Test
    fun sanitized_strips_directory_segments() {
        // Traversal attempts resolve to a flat filename inside the drop dir.
        assertEquals("passwd", ContentDropManager.sanitized("../../etc/passwd"))
        assertEquals("pack.json", ContentDropManager.sanitized("pack.json"))
    }
}

class BackupMergeTest {

    private fun row(id: String, stamp: Long, tag: String) =
        BackupMerge.rowOf(id, stamp, JSONObject().put("tag", tag))

    @Test
    fun envelope_roundtrips() {
        val snap = BackupMerge.Snapshot(
            1, "Pixel", 1_700_000_000_000,
            mapOf("srs_card_state" to listOf(row("card-1", 5, "a")))
        )
        val parsed = BackupMerge.parse(BackupMerge.envelope(snap).toString())
        assertNotNull(parsed)
        assertEquals("Pixel", parsed!!.deviceLabel)
        assertEquals(1, parsed.tables["srs_card_state"]!!.size)
        assertEquals("a", parsed.tables["srs_card_state"]!![0].payload.getString("tag"))
    }

    @Test
    fun parse_rejects_foreign_type() {
        assertNull(BackupMerge.parse("""{"type":"something-else"}"""))
    }

    @Test
    fun parse_rejects_foreign_schema_version() {
        val snap = BackupMerge.Snapshot(
            BackupMerge.SCHEMA_VERSION, "Pixel", 1_700_000_000_000,
            mapOf("srs_card_state" to listOf(row("card-1", 5, "a")))
        )
        val json = BackupMerge.envelope(snap).put("schemaVersion", 99).toString()
        assertNull(BackupMerge.parse(json))
    }

    @Test
    fun merge_newer_stamp_wins_and_ties_keep_local() {
        val local = mapOf("t" to listOf(row("a", 100, "local"), row("b", 10, "local-only")))
        val incoming = mapOf("t" to listOf(row("a", 200, "newer-remote"), row("a", 50, "older-remote"), row("c", 1, "remote-only")))
        val merged = BackupMerge.merge(local, incoming)["t"]!!.associateBy { it.id }
        assertEquals("newer-remote", merged["a"]!!.payload.getString("tag"))
        assertEquals("local-only", merged["b"]!!.payload.getString("tag"))
        assertEquals("remote-only", merged["c"]!!.payload.getString("tag"))
    }
}
