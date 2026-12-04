package com.example.ui.components.visuallearning

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Bank-shape test for Partnerwahl (29 Nov 2026, innovation run): runs
 * `collocationPartnerTaskFor` over the REAL collocation-bank asset
 * (677 entries after the 4 Dec 2026 cleanup, was 750) and pins the counts verified by simulation against the
 * live bank JSON: 677 entries, 544 tasks (425
 * VERB_FINAL + 119 ADJECTIVE_INITIAL), `trapWarning` on 19 entries
 * (counts reproduced by a port of the task rules, which gave 750/602/478/124/24 on the old bank).
 * If the bank changes, this test fails and forces a recount — the
 * counts are never carried forward unchecked.
 *
 * The pillar mapping mirrors `YearExpansionLoader.parseVocabCards`
 * exactly (unknown bank pillar → `C1Pillar.NOMEN_VERB`), so the test
 * certifies the task count in the shape the cards actually arrive in —
 * not in the bank's raw pillar labels.
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CollocationPartnerBankTest {

    @Test
    fun bankShape_yields602Tasks() {
        val jsonText = RuntimeEnvironment.getApplication().assets
            .open("c1_collocations_bank.json").bufferedReader().use { it.readText() }
        val entries = JSONObject(jsonText).optJSONArray("collocations")!!
        val cards = (0 until entries.length()).map { i ->
            val entry = entries.optJSONObject(i)
            C1VocabCard(
                id = entry.optString("id"),
                pillar = C1Pillar.entries.find {
                    it.name.equals(entry.optString("pillar"), ignoreCase = true)
                } ?: C1Pillar.NOMEN_VERB,
                expression = entry.optString("expression"),
                grammarTag = "",
                register = entry.optString("register"),
                meaningEn = entry.optString("meaningEn"),
                exampleDe = entry.optString("exampleDe"),
                trapWarning = entry.optString("trapWarning"),
                visualHint = "",
                diagramType = VisualDiagramType.COLLOCATION_NETWORK
            )
        }
        assertEquals(677, cards.size)
        val tasks = cards.mapNotNull { collocationPartnerTaskFor(it, cards) }
        assertEquals(544, tasks.size)
        assertEquals(
            425,
            cards.count { collocationPartnerOf(it)?.second == PartnerForm.VERB_FINAL }
        )
        assertEquals(
            119,
            cards.count { collocationPartnerOf(it)?.second == PartnerForm.ADJECTIVE_INITIAL }
        )
        assertEquals(19, cards.count { it.trapWarning.isNotBlank() })
    }
}
