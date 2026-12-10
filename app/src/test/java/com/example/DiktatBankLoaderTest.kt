package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.DiktatBankLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Diktat bank loader (4 Dec 2026, Instinct): inline fixtures plus the real asset. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DiktatBankLoaderTest {
    private fun item(id: String, extra: String = "") =
        """{"id":"$id","format":"DIKTAT","audioFile":"$id.mp3","audioDurationSec":3.0,"referenceTextDe":"Das ist ein Satz.","wordCount":4,""" +
            """"source":{"sentenceUrl":"https://tatoeba.org/en/sentences/show/1","textLicense":"CC-BY-2.0-FR","audioLicense":"CC-BY-4.0","textAuthor":"A","speaker":"B","attribution":"Satz 1 von A"}$extra}"""

    private fun root(vararg i: String) = JSONObject("""{"tasks":[${i.joinToString(",")}]}""")

    @Test fun validItemParsesWithAttribution() {
        val r = DiktatBankLoader.parse(root(item("a")))
        assertEquals(1, r.size)
        assertEquals("Satz 1 von A", r[0].attributionDe)
        assertEquals("CC-BY-4.0", r[0].audioLicence)
    }

    @Test fun badItemsDroppedDuplicateKeepsFirst() {
        val noAttr = item("n").replace("\"attribution\":\"Satz 1 von A\"", "\"attribution\":\"\"")
        val http = item("h").replace("https://", "http://")
        val wrongFormat = item("w").replace("DIKTAT", "MC")
        val r = DiktatBankLoader.parse(root(noAttr, http, wrongFormat, item("ok"), item("ok")))
        assertEquals(listOf("ok"), r.map { it.id })
    }

    @Test fun realAssetLoadsTwentyItemsWithAudioFiles() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val items = DiktatBankLoader.load(ctx)
        assertEquals(33, items.size)
        items.forEach {
            assertTrue("audio ${it.audioFile}", ctx.assets.open("${DiktatBankLoader.AUDIO_DIR}/${it.audioFile}").use { s -> s.available() > 1000 })
            assertTrue(it.referenceTextDe.split(" ").size >= 9)
        }
    }
}
