package com.example

import com.example.data.curriculum.HoerenPruefungsformatLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * G3 (3 Dec 2026, Instinct, lane K): the Hören exam-format bank stays structurally
 * valid, honest about being a format simulation, and traceable to the listening
 * episodes it derives from. "stimmt" statements must be verbatim key-term glosses of
 * their episode; "stimmt nicht" statements are authored counter-claims. Structural
 * checks only; German correctness of individual items is editorial review.
 */
class HoerenPruefungsformatBankIntegrityTest {
    private val root: JSONObject by lazy {
        val path = listOf(
            "src/main/assets/c1_hoeren_pruefungsformat_bank.json",
            "app/src/main/assets/c1_hoeren_pruefungsformat_bank.json"
        ).first { File(it).exists() }
        JSONObject(File(path).readText())
    }

    private val episodeGlosses: Map<String, List<String>> by lazy { episodeTerms.mapValues { it.value.map { p -> p.second } } }

    private val episodeTerms: Map<String, List<Pair<String, String>>> by lazy {
        val path = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .first { File(it).exists() }
        val bundle = JSONObject(File(path).readText())
        val episodes = bundle.getJSONArray("lessonListeningEpisodes")
        (0 until episodes.length()).associate { i ->
            val e = episodes.getJSONObject(i)
            val pairs = mutableListOf<Pair<String, String>>()
            val terms = e.optJSONArray("keyTerms")
            if (terms != null) {
                for (j in 0 until terms.length()) {
                    // keyTerms mixes 3-element [term, pos, gloss] arrays with plain
                    // string entries; only array entries carry a checkable gloss.
                    val t = terms.optJSONArray(j) ?: continue
                    if (t.length() >= 3) pairs.add(t.getString(0) to t.getString(2))
                }
            }
            e.getString("unitId") to pairs
        }
    }

    @Test
    fun bankIsCompleteHonestTraceableAndLoadable() {
        assertTrue("simulation must be labelled", root.getString("noticeDe").contains("Simulation"))
        assertTrue(
            "simulation must not pose as original exam material",
            root.getString("noticeDe").contains("kein Original-Prüfungsmaterial")
        )
        assertTrue(root.getString("reviewStatus").contains("review pending"))

        val episodes = root.getJSONArray("episodes")
        assertEquals(episodes.length(), root.getInt("episodeCount"))
        assertTrue("expected a substantial share of the 46 episodes", episodes.length() >= 20)

        // Coverage must match exactly the episodes with usable source glosses;
        // excluded episodes must be listed honestly.
        val usable = episodeTerms.filterValues { pairs ->
            pairs.count { it.first.length > 3 && it.second.length > 40 } >= 3
        }.keys
        val covered = (0 until episodes.length()).map { episodes.getJSONObject(it).getString("unitId") }.toSet()
        assertEquals("coverage must equal the usable-source episodes", usable, covered)
        val excluded = (0 until root.getJSONArray("excludedUnitIds").length())
            .map { root.getJSONArray("excludedUnitIds").getString(it) }.toSet()
        assertEquals(46, covered.size + excluded.size)

        for (i in 0 until episodes.length()) {
            val e = episodes.getJSONObject(i)
            val unitId = e.getString("unitId")
            assertTrue("$unitId: audioUrl", e.getString("audioUrl").startsWith("http"))
            val zu = e.getJSONObject("zuordnung").getJSONArray("items")
            assertTrue("$unitId: at least 3 Zuordnung items", zu.length() >= 3)
            val terms = mutableSetOf<String>()
            for (j in 0 until zu.length()) {
                val item = zu.getJSONObject(j)
                assertTrue("$unitId: duplicate term", terms.add(item.getString("term")))
                assertTrue("$unitId: statement blank", item.getString("statement").isNotBlank())
                // Every Zuordnung statement must be a verbatim gloss of this episode.
                assertTrue(
                    "$unitId: Zuordnung statement not traceable: ${item.getString("statement").take(50)}",
                    item.getString("statement") in (episodeGlosses[unitId] ?: emptyList())
                )
            }
            val st = e.getJSONArray("statements")
            var trueCount = 0
            var falseCount = 0
            val texts = mutableSetOf<String>()
            for (j in 0 until st.length()) {
                val s = st.getJSONObject(j)
                assertTrue("$unitId: duplicate statement", texts.add(s.getString("text")))
                if (s.getBoolean("isTrue")) {
                    trueCount++
                    assertTrue(
                        "$unitId: stimmt statement must be a verbatim gloss",
                        s.getString("text") in (episodeGlosses[unitId] ?: emptyList())
                    )
                } else {
                    falseCount++
                }
            }
            assertTrue("$unitId: needs both true and false statements", trueCount >= 1 && falseCount >= 1)
        }

        // The loader parses the same asset without dropping episodes.
        assertEquals(episodes.length(), HoerenPruefungsformatLoader.parse(root).size)
    }
}
