package com.example

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Listening-difficulty rules for the required C1 path:
 * - no B1-labelled source on the required path (stages 0-6 non-expansion units);
 * - adapted DW material must be flagged optionalWarmup (excluded from C1 coverage);
 * - every episode carries a visible difficulty and speechType label;
 * - replaced episodes are honestly marked metadata_only until their content is reviewed.
 */
class ListeningPathIntegrityTest {
    private val bundle: JSONObject by lazy {
        val f = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .map(::File).first { it.exists() }
        JSONObject(f.readText())
    }

    @Test fun noB1LabelledSourceOnRequiredPath() {
        val eps = bundle.getJSONArray("lessonListeningEpisodes")
        for (i in 0 until eps.length()) {
            val e = eps.getJSONObject(i)
            val onRequiredPath = !e.getString("unitId").startsWith("c1x")
            if (onRequiredPath) {
                assertTrue(
                    "${e.getString("unitId")}: B1 source must not sit on the required C1 path (${e.optString("sourceLabel")})",
                    !e.optString("sourceLabel").contains("B1")
                )
            }
        }
    }

    @Test fun adaptedMaterialIsOptionalWarmupAndLabelled() {
        val eps = bundle.getJSONArray("lessonListeningEpisodes")
        var adapted = 0
        for (i in 0 until eps.length()) {
            val e = eps.getJSONObject(i)
            if (e.optString("speechType") == "adaptiert") {
                adapted++
                assertTrue("${e.getString("unitId")}: adapted audio must be optionalWarmup", e.getBoolean("optionalWarmup"))
                assertTrue("${e.getString("unitId")}: adapted difficulty must name its real level", e.getString("difficulty").contains("adaptiert"))
            }
            assertTrue("${e.getString("unitId")}: difficulty label required", e.getString("difficulty").isNotBlank())
            assertTrue("${e.getString("unitId")}: speechType required", e.getString("speechType").isNotBlank())
        }
        assertTrue("expected the adapted warm-up episodes to stay flagged", adapted >= 6)
    }

    @Test fun replacedEpisodesAreHonestAboutReviewStatus() {
        val replaced = setOf("s2-psy-attention", "s0-diagnose", "s0-profile", "s6-specialist", "s6-retention", "s6-checkpoint", "s6-general")
        val eps = bundle.getJSONArray("lessonListeningEpisodes")
        var found = 0
        for (i in 0 until eps.length()) {
            val e = eps.getJSONObject(i)
            if (e.getString("unitId") in replaced) {
                found++
                assertTrue(
                    "${e.getString("unitId")}: new episode must not claim reviewed content",
                    e.getString("review") == "metadata_only"
                )
                assertTrue("${e.getString("unitId")}: no invented quiz for unreviewed audio", e.getJSONArray("quiz").length() == 0)
            }
        }
        assertEquals(7, found)
    }
}
