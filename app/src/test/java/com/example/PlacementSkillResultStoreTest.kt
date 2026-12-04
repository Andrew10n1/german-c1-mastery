package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.PlacementSkillResultStore
import com.example.domain.engine.CanDoRating
import com.example.domain.engine.ObjectiveAnswer
import com.example.domain.engine.PlacementEvidence
import com.example.domain.engine.PlacementSkill
import com.example.domain.engine.PlacementSkillProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlacementSkillResultStoreTest {
    private val profile = PlacementSkillProfile.build(
        objective = List(3) { ObjectiveAnswer(PlacementSkill.LESEN, 3, true) },
        canDo = listOf(CanDoRating(PlacementSkill.SPRECHEN, 3, 2)),
        grammarMastery = 60f,
        speakingRecordingScore = 50f
    )

    @Test
    fun jsonRoundTrip_keepsEveryRowField() {
        val back = PlacementSkillResultStore.fromJson(PlacementSkillResultStore.toJson(profile))
        assertNotNull(back)
        assertEquals(profile.rows.map { it.skill }, back!!.rows.map { it.skill })
        profile.rows.zip(back.rows).forEach { (a, b) ->
            assertEquals(a.levelLabel, b.levelLabel); assertEquals(a.evidence, b.evidence)
            assertEquals(a.evidenceCount, b.evidenceCount); assertEquals(a.score, b.score, 0.001f)
            assertEquals(a.extraRecordingLevel, b.extraRecordingLevel)
        }
        assertEquals(PlacementEvidence.OFFEN, back.rows.first { it.skill == PlacementSkill.HOEREN }.evidence)
    }

    @Test
    fun garbageJson_isNullNotACrash() {
        assertNull(PlacementSkillResultStore.fromJson("not json"))
        assertNull(PlacementSkillResultStore.fromJson("[]"))
    }

    @Test
    fun saveThenLoad_returnsLatestOnly() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertNull(PlacementSkillResultStore.load(ctx))
        PlacementSkillResultStore.save(ctx, profile, nowMs = 111L)
        PlacementSkillResultStore.save(ctx, profile, nowMs = 222L)
        assertEquals(222L, PlacementSkillResultStore.load(ctx)!!.savedAtMs)
    }
}
