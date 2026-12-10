package com.example

import com.example.data.curriculum.HoerenPassageLoader
import com.example.data.curriculum.HoerenPracticeLoader
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Hören practice pool loader (4 Dec 2026, Instinct): inline fixtures plus the real 77-item asset. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerenPracticeLoaderTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private fun passage(id: String, answer: String = "a") =
        """{"passage_id":"$id","article":"X","source":"https://de.wikipedia.org/wiki/X","audio_file_in_lane_S_bundle":"pas/$id.mp3",""" +
            """"audio_source":"https://commons.wikimedia.org/wiki/File:x.ogg","text_licence":"CC BY-SA 4.0","audio_licence":"CC BY-SA 3.0",""" +
            """"items":[{"n":1,"question":"Frage?","options":{"a":"eins","b":"zwei","c":"drei"},"answer":"$answer","evidence":"e"}]}"""

    @Test fun validPassageParsesWithLabels() {
        val r = HoerenPracticeLoader.parse(JSONObject("""{"passages":[${passage("p1")}]}"""))
        assertEquals(1, r.size)
        // 7 Dec 2026: the default label now says "modellgeschätzt" (owner decision); it used to say "Instinct".
        assertTrue(r[0].itemsLabelDe.contains("modellgeschätzt"))
        assertTrue(r[0].itemsLabelDe.contains("nicht von Menschen geprüft"))
        assertTrue(r[0].audioLabelDe.contains("nicht von Menschen"))
        assertTrue("an item without the flag is treated as model-drafted", r[0].items.all { it.modelDrafted })
    }

    @Test fun answerOutsideOptionsSkipsPassageAndDuplicateKeepsFirst() {
        val r = HoerenPracticeLoader.parse(JSONObject("""{"passages":[${passage("p1")},${passage("p1")},${passage("p2", "z")}]}"""))
        assertEquals(listOf("p1"), r.map { it.passageId })
    }

    // 7 Dec 2026: revised pool, 39 passages / 364 questions (was 31 / 156). Detailed checks: HoerenPracticeIntegrityTest.
    @Test fun realAssetHas364ItemsOver39PassagesWithAudioAndTranscript() {
        val r = HoerenPracticeLoader.parse(JSONObject(File(dir, HoerenPracticeLoader.FILE).readText()))
        assertEquals(39, r.size)
        assertEquals(364, r.sumOf { it.items.size })
        val transcripts = HoerenPassageLoader.parse(JSONArray(File(dir, HoerenPassageLoader.FILE).readText())).map { it.id }.toSet()
        r.forEach {
            assertTrue(it.passageId, File(dir, "${HoerenPassageLoader.AUDIO_DIR}/${it.audioFile}").isFile)
            assertTrue(it.passageId, it.passageId in transcripts)
        }
    }
}
