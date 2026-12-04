package com.example

import com.example.domain.engine.CanDoRating
import com.example.domain.engine.ObjectiveAnswer
import com.example.domain.engine.PlacementEvidence
import com.example.domain.engine.PlacementSkill
import com.example.domain.engine.PlacementSkillProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementSkillProfileTest {
    @Test
    fun profileAlwaysHasFiveRowsInFixedOrder() {
        val p = PlacementSkillProfile.build(emptyList(), emptyList(), null)
        assertEquals(
            listOf("Hören", "Sprechen", "Lesen", "Schreiben", "Grammatik"),
            p.rows.map { it.skill.labelDe }
        )
        assertTrue(p.rows.all { it.evidence == PlacementEvidence.OFFEN })
        assertNull(p.weakest)
    }

    @Test
    fun correctHardItemsRaiseListening_wrongOnesLowerIt() {
        val good = PlacementSkillProfile.build(
            List(4) { ObjectiveAnswer(PlacementSkill.HOEREN, 4, true) }, emptyList(), null
        ).rows.first { it.skill == PlacementSkill.HOEREN }
        val bad = PlacementSkillProfile.build(
            List(4) { ObjectiveAnswer(PlacementSkill.HOEREN, 2, false) }, emptyList(), null
        ).rows.first { it.skill == PlacementSkill.HOEREN }
        assertTrue(good.score > 50f)
        assertTrue(bad.score < 50f)
        assertEquals(PlacementEvidence.GEMESSEN, good.evidence)
        assertEquals(4, good.evidenceCount)
    }

    @Test
    fun scoresStayInsideB1FloorAndC1Ceiling() {
        val low = PlacementSkillProfile.build(
            List(30) { ObjectiveAnswer(PlacementSkill.LESEN, 1, false) }, emptyList(), null
        ).rows.first { it.skill == PlacementSkill.LESEN }
        val high = PlacementSkillProfile.build(
            List(30) { ObjectiveAnswer(PlacementSkill.LESEN, 5, true) }, emptyList(), null
        ).rows.first { it.skill == PlacementSkill.LESEN }
        assertTrue(low.score >= 25f)
        assertTrue(high.score <= 95f)
    }

    @Test
    fun speakingAndWritingAreSelfRated_andLabelledAsSuch() {
        val p = PlacementSkillProfile.build(
            emptyList(),
            listOf(
                CanDoRating(PlacementSkill.SPRECHEN, 3, 2),
                CanDoRating(PlacementSkill.SCHREIBEN, 3, 0)
            ),
            null
        )
        val sp = p.rows.first { it.skill == PlacementSkill.SPRECHEN }
        val wr = p.rows.first { it.skill == PlacementSkill.SCHREIBEN }
        assertEquals(PlacementEvidence.SELBST, sp.evidence)
        assertTrue(sp.score > wr.score)
    }

    @Test
    fun recordingEstimateIsSeparateExtra_notMixedIntoTheSelfRating() {
        val p = PlacementSkillProfile.build(
            emptyList(), listOf(CanDoRating(PlacementSkill.SPRECHEN, 3, 2)), null,
            speakingRecordingScore = 40f
        )
        val sp = p.rows.first { it.skill == PlacementSkill.SPRECHEN }
        val selfOnly = PlacementSkillProfile.build(
            emptyList(), listOf(CanDoRating(PlacementSkill.SPRECHEN, 3, 2)), null
        ).rows.first { it.skill == PlacementSkill.SPRECHEN }
        assertEquals(selfOnly.score, sp.score, 0.001f)
        assertEquals(40f, sp.extraRecordingScore!!, 0.001f)
        assertNotNull(sp.extraRecordingLevel)
    }

    @Test
    fun recordingAloneIsLabelledAsRoughEstimate() {
        val sp = PlacementSkillProfile.build(emptyList(), emptyList(), null, speakingRecordingScore = 70f)
            .rows.first { it.skill == PlacementSkill.SPRECHEN }
        assertEquals(PlacementEvidence.AUFNAHME, sp.evidence)
    }

    @Test
    fun levelLabelsFollowTheBands() {
        assertEquals("B1", PlacementSkillProfile.levelLabel(30f))
        assertEquals("B2", PlacementSkillProfile.levelLabel(45f))
        assertEquals("B2+", PlacementSkillProfile.levelLabel(55f))
        assertEquals("C1", PlacementSkillProfile.levelLabel(70f))
        assertEquals("C1+", PlacementSkillProfile.levelLabel(90f))
    }

    @Test
    fun weakestIgnoresOpenRows() {
        val p = PlacementSkillProfile.build(
            List(3) { ObjectiveAnswer(PlacementSkill.HOEREN, 2, false) }, emptyList(), 80f
        )
        assertEquals(PlacementSkill.HOEREN, p.weakest!!.skill)
    }
}
