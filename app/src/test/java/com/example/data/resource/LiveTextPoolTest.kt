package com.example.data.resource

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.engine.TextLevelEstimator.Band
import com.example.domain.model.C1Pillar
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Text des Tages (8 Dec 2026): pool selection, the picker seam, flagged filtering, beat choice. UNRUN: no JDK/SDK here. */
class LiveTextPoolTest {
    private val body = "Das ist ein langer Satz. ".repeat(30)

    private fun text(id: String, band: Band? = null, chars: String = body) =
        RealTextAttachment(id, "Titel $id", "Quelle", "https://example.org/$id", chars, band)

    private fun ex(id: String) = ArticleExercise(id, "a _____ b", "a b c", listOf("x", "y", "z", "b"), 3, "b")

    @Before fun setUp() {
        LiveTextPool.clear()
        ExerciseFeedbackStore.clear()
    }

    @After fun tearDown() {
        LiveTextPool.clear()
        ExerciseFeedbackStore.clear()
    }

    @Test fun emptyPoolOffersNothingSoTheSessionIsUnchangedOffline() {
        assertNull(LiveTextPool.attachmentFor(20_000L))
    }

    @Test fun unusableTextsAreDroppedAndAnEmptyUpdateKeepsThePool() {
        LiveTextPool.update(listOf(text("short", chars = "kurz"), text("")))
        assertTrue(LiveTextPool.snapshot().isEmpty())
        LiveTextPool.update(listOf(text("a")))
        LiveTextPool.update(listOf(text("short", chars = "kurz")))
        assertEquals(listOf("a"), LiveTextPool.snapshot().map { it.id })
    }

    @Test fun calibratedLearnerGetsTheNearestBandFirstUncalibratedKeepsOrder() {
        val pool = listOf(text("c2", Band.C2), text("b2", Band.B2), text("c11", Band.C1_1), text("none", null))
        LiveTextPool.update(pool, comfort = Band.C1_1)
        assertEquals("c11", LiveTextPool.snapshot().first().id)
        assertEquals("none", LiveTextPool.snapshot().last().id)
        LiveTextPool.update(pool, comfort = null)
        assertEquals(listOf("c2", "b2", "c11", "none"), LiveTextPool.snapshot().map { it.id })
    }

    @Test fun oneTextPerDayStableWithinTheDayAndCyclingAcrossDays() {
        LiveTextPool.update((1..8).map { text("t$it") })
        assertEquals(LiveTextPool.attachmentFor(20_100L), LiveTextPool.attachmentFor(20_100L))
        val week = (20_100L..20_110L).map { LiveTextPool.attachmentFor(it)!!.id }.toSet()
        assertTrue(week.size > 1 && week.size <= LiveTextPool.TOP_FIT)
        assertNotNull(LiveTextPool.attachmentFor(-5L))
    }

    @Test fun exercisesComeThroughTheSeamAndFlaggedItemsAreFilteredOut() {
        val asked = mutableListOf<Int>()
        val picker = SessionExercisePicker { _, max ->
            asked += max
            (1..max).map { ex("e$it") }
        }
        ExerciseFeedbackStore.markFlagged("e1")
        ExerciseFeedbackStore.markFlagged("e2")
        val out = LiveTextPool.exercisesFor("irgendein Text", picker, 3)
        assertEquals(listOf("e3", "e4", "e5"), out.map { it.id })
        assertEquals(5, asked.single())
        assertTrue(LiveTextPool.exercisesFor("x", picker, 0).isEmpty())
    }

    @Test fun defaultPickerIsTheExistingExtractorAndNeedsRanks() {
        val ranks = mapOf("langer" to 1200, "satz" to 900, "ist" to 5)
        val joined = "Das ist ein sehr langer Satz mit genügend Wörtern für eine Übung hier."
        val picked = SessionExercisePicker.default(ranks).pick(joined, 3)
        assertEquals(ArticleExerciseExtractor.gapExercises(listOf(joined), ranks, 3, joined.hashCode().toLong()), picked)
        assertTrue(SessionExercisePicker.default(emptyMap()).pick("Text", 3).isEmpty())
    }

    @Test fun textBeatIsTheReadingBeatElseMediaElseFirstAndNoneWithoutText() {
        fun beat(id: String, type: DailyBeatType) = DailySessionBeat(
            id = id, sectorNumber = 0, beatType = type, title = id, controllerReason = "r", estimatedMinutes = 5, targetPillar = C1Pillar.RHETORIK
        )
        val a = beat("a", DailyBeatType.ADAPTIVE_PROBE_BURST)
        val media = beat("m", DailyBeatType.NATIVE_MEDIA_IMMERSION)
        assertEquals(-1, StintSequenceOptimizer.chooseTextBeatIndex(listOf(a, media), hasText = false))
        assertEquals(-1, StintSequenceOptimizer.chooseTextBeatIndex(emptyList(), hasText = true))
        assertEquals(1, StintSequenceOptimizer.chooseTextBeatIndex(listOf(a, media), hasText = true))
        assertEquals(0, StintSequenceOptimizer.chooseTextBeatIndex(listOf(a, a.copy(id = "b")), hasText = true))
        assertNull(a.realText)
    }
}
