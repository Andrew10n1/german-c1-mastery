package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.YearExpansionLoader
import com.example.domain.engine.ContentTrustGate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Task 1 integration test: authentic listening missions must never present
 * fabricated transcripts or fictional contexts as if they came from the linked
 * real podcast episode. This test reads the actual bundled asset through the
 * real loader and asserts the integrity contract end-to-end.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticMissionIntegrityTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun assetMissions(): JSONObject =
        JSONObject(context.assets.open("c1_year_authentic_missions.json").bufferedReader().use { it.readText() })

    @Test
    fun `no bundled mission carries a fictional transcript`() {
        val missions = assetMissions().getJSONArray("authenticMissions")
        val offenders = mutableListOf<String>()
        for (i in 0 until missions.length()) {
            val m = missions.getJSONObject(i)
            val transcriptDe = m.optString("transcriptDe")
            val transcriptEn = m.optString("transcriptEn")
            val origin = m.optString("transcriptOrigin", "PUBLISHER")
            val id = m.optString("id")
            // A real transcript (PUBLISHER) may be non-blank; a synthetic or
            // absent transcript must be blank and declared honestly.
            val fictionalText = transcriptDe.contains("fiktiv", ignoreCase = true) ||
                transcriptDe.contains("KI-generiert", ignoreCase = true) ||
                transcriptEn.contains("fictional", ignoreCase = true) ||
                transcriptEn.contains("AI-generated", ignoreCase = true)
            if (fictionalText) offenders += "$id (fictional text still present)"
            if (origin == "NONE" && transcriptDe.isNotBlank()) {
                offenders += "$id (NONE origin but transcript non-blank)"
            }
        }
        assertTrue("Bundled authentic missions contain fictional transcripts: $offenders", offenders.isEmpty())
    }

    @Test
    fun `all bundled missions use honest listen-only provenance`() {
        val missions = assetMissions().getJSONArray("authenticMissions")
        assertTrue("Expected bundled missions", missions.length() > 0)
        for (i in 0 until missions.length()) {
            val m = missions.getJSONObject(i)
            assertEquals(
                "${m.optString("id")} must declare NONE transcript origin",
                "NONE",
                m.optString("transcriptOrigin", "PUBLISHER")
            )
            assertEquals("${m.optString("id")} transcriptDe must be blank", "", m.optString("transcriptDe"))
            // Comprehension probes must not reference fictional source content.
            val probes = m.optJSONArray("comprehensionProbes")
            if (probes != null) {
                for (j in 0 until probes.length()) {
                    val snippet = probes.getJSONObject(j).optString("contextSnippet")
                    assertFalse(
                        "${m.optString("id")} probe still has fictional context",
                        snippet.contains("fiktiv", ignoreCase = true) ||
                            snippet.contains("KI-generiert", ignoreCase = true)
                    )
                }
            }
        }
    }

    @Test
    fun `loaded missions pass trust gate as honest listen-only practice`() {
        val loaded = YearExpansionLoader.extractAuthenticListeningMissionsForTest(context)
        assertTrue("Missions must load from the asset", loaded.isNotEmpty())
        val report = ContentTrustGate.gate(emptyList(), loaded)
        assertEquals(
            "All honest listen-only missions should pass the trust gate",
            loaded.size,
            report.passedListening.size
        )
        assertEquals("No missions should be dropped", 0, report.droppedListening)
        report.passedListening.forEach { mission ->
            assertEquals("NONE", mission.transcriptOrigin)
            assertEquals("Each passed mission keeps its feed provenance", true, mission.podcastFeedId.isNotBlank())
        }
    }

    @Test
    fun `a fictional transcript injected into a loaded mission is rejected by the gate`() {
        val loaded = YearExpansionLoader.extractAuthenticListeningMissionsForTest(context)
        val tampered = loaded.first().copy(
            id = "tampered_fictional",
            transcriptDe = "KI-generierter, fiktiver Übungskontext. Kein Transkript der echten Folge.",
            transcriptOrigin = "AI_GENERATED"
        )
        val report = ContentTrustGate.gate(emptyList(), listOf(tampered))
        assertTrue(
            "A mission that presents an AI transcript as authentic must be dropped",
            report.passedListening.isEmpty()
        )
        assertEquals(1, report.droppedListening)
        assertTrue(report.dropReasons.any { it.contains("synthetic transcript") })
    }
}
