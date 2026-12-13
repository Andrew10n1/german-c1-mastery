package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.audio.NativeSpeedClipsLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class NativeSpeedClipsLoaderTest {
    private fun cue(t: String, s: Long, c: Double) = """{"t":"$t","s":$s,"e":${s + 2000},"c":$c,"m":0.5}"""
    private fun clip(id: String, sps: Double, conf: Double = 0.95, url: String = "https://example.org/a.mp3", cues: String? = null) =
        """{"id":"$id","show":"S","publisher":"P","episodeTitle":"E","episodeUrl":"https://example.org/e","audioUrl":"$url",
        "startMs":1000,"endMs":241000,"wpm":180,"sps":$sps,"informalPerMin":5.0,"confidence":$conf,"topics":["ALLTAG"],
        "cues":[${cues ?: (0..4).joinToString(",") { cue("Satz $it hier.", 1000L + it * 3000, 0.9) }}]}"""
    private fun root(notice: String, vararg clips: String) =
        JSONObject("""{"noticeDe":"$notice","clips":[${clips.joinToString(",")}]}""")

    private val label = "Maschinell transkribiert (Whisper) – modellgeschätzt"

    @Test fun parsesAGoodClipAndKeepsOnlyConfidentCues() {
        val withLow = (0..4).joinToString(",") { cue("Satz $it hier.", 1000L + it * 3000, 0.9) } + "," + cue("unsicher", 20000, 0.4)
        val r = NativeSpeedClipsLoader.parse(root(label, clip("a", 5.0, cues = withLow)))
        assertEquals(1, r.clips.size)
        assertEquals(5, r.clips[0].cues.size)
        assertTrue(r.skipped.isEmpty())
    }

    @Test fun fileWithoutTheMachineTranscriptLabelShowsNothing() {
        val r = NativeSpeedClipsLoader.parse(root("Transkript", clip("a", 5.0)))
        assertTrue(r.clips.isEmpty())
        assertEquals(1, r.skipped.size)
    }

    @Test fun refusesInsecureLowConfidenceAndThinClips() {
        val r = NativeSpeedClipsLoader.parse(
            root(label,
                clip("http", 5.0, url = "http://example.org/a.mp3"),
                clip("low", 5.0, conf = 0.5),
                clip("thin", 5.0, cues = cue("nur einer", 1000, 0.9)),
                clip("dup", 5.0), clip("dup", 6.0))
        )
        assertEquals(listOf("dup"), r.clips.map { it.id })
        assertEquals(4, r.skipped.size)
    }

    @Test fun fastestClipComesFirst() {
        val r = NativeSpeedClipsLoader.parse(root(label, clip("slow", 3.9), clip("fast", 6.1), clip("mid", 5.0)))
        assertEquals(listOf("fast", "mid", "slow"), NativeSpeedClipsLoader.byTempo(r.clips).map { it.id })
    }

    @Test fun shippedAssetParsesAndEveryClipIsHttpsAndConfident() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = NativeSpeedClipsLoader.load(ctx).getOrThrow()
        assertTrue("no clips parsed; skipped=${r.skipped.take(3)}", r.clips.isNotEmpty())
        assertTrue(r.noticeDe.contains("modellgeschätzt"))
        r.clips.forEach {
            assertTrue(it.audioUrl.startsWith("https://"))
            assertTrue(it.cues.all { c -> c.confidence >= NativeSpeedClipsLoader.MIN_CUE_CONFIDENCE })
        }
    }
}

class SchnellHoerenHelpersTest {
    @Test fun heardCountIgnoresPunctuationOnlyTokens() {
        val marks = listOf(
            com.example.ui.screens.MarkedWord("Der", com.example.ui.screens.WordMark.HEARD),
            com.example.ui.screens.MarkedWord("Brief", com.example.ui.screens.WordMark.MISSED),
            com.example.ui.screens.MarkedWord("–", com.example.ui.screens.WordMark.NEUTRAL),
            com.example.ui.screens.MarkedWord("kam", com.example.ui.screens.WordMark.HEARD)
        )
        assertEquals(2 to 3, com.example.ui.screens.schnellHoerenHeard(marks))
        assertEquals(0 to 0, com.example.ui.screens.schnellHoerenHeard(emptyList()))
    }
}
