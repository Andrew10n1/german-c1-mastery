package com.example.domain.engine

import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure behaviour of the "5 Min" / "Standard" / "Lang" planner (8 Dec 2026). */
class SessionLengthPlannerTest {

    private fun card(due: Boolean) = PrioritizedSrsCard(
        card = C1VocabCard(
            id = "c", pillar = C1Pillar.MODALPARTIKELN, expression = "x", grammarTag = "g", register = "r",
            meaningEn = "m", exampleDe = "e", trapWarning = "t", visualHint = "v",
            diagramType = VisualDiagramType.COLLOCATION_NETWORK
        ),
        state = SrsCardStateEntity("c", 4f, 5f, 3, 1, 1_000L, 3),
        isDue = due, roiScore = 1f, priorityScore = 1f, controllerTag = "t"
    )

    private fun beat(
        id: String,
        type: DailyBeatType,
        minutes: Int = 5,
        evpm: Float = 1f,
        phase: SessionPhase? = null,
        dueReview: Boolean = false,
        lesson: String? = null
    ) = DailySessionBeat(
        id = id, sectorNumber = 1, beatType = type, title = id, controllerReason = "r",
        estimatedMinutes = minutes, targetPillar = C1Pillar.MODALPARTIKELN, evPerMinute = evpm,
        srsCards = if (dueReview) listOf(card(true)) else emptyList(),
        sessionPhase = phase, authenticLessonId = lesson
    )

    private val queue = listOf(
        beat("listen", DailyBeatType.BLIND_LISTENING_SCENE, 6, 4f, SessionPhase.LISTEN),
        beat("speak", DailyBeatType.SPONTANEOUS_SPEAKING, 6, 2f, SessionPhase.PRODUCE),
        beat("blue", DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, 5, 3f, SessionPhase.LANGUAGE),
        beat("srs", DailyBeatType.SRS_VOCAB_BURST, 4, 1f, SessionPhase.RETAIN, dueReview = true),
        beat("probe", DailyBeatType.ADAPTIVE_PROBE_BURST, 3, 0.5f, SessionPhase.REFINE)
    )

    @Test fun standardIsTheQueueUnchanged() {
        val plan = SessionLengthPlanner.plan(SessionLength.STANDARD, queue, emptyList())
        assertFalse(plan.changed)
        assertEquals(queue, plan.beats)
        assertEquals(24, plan.estimatedMinutes)
    }

    @Test fun quickKeepsTheDueReviewAndTheBestEvPerMinuteWithinThreeBeats() {
        val plan = SessionLengthPlanner.plan(SessionLength.QUICK, queue, emptyList())
        assertTrue(plan.changed)
        // review (4 min) + listen (4 EV/min, 6 min) = 10 > cap 8, but fewer than two beats may not stop it;
        // the third pick must respect the cap, so only two beats remain.
        assertEquals(listOf("listen", "srs"), plan.beats.map { it.id })
        assertTrue(plan.beats.any(SessionLengthPlanner::isDueReviewBeat))
        assertEquals(listOf(1, 2), plan.beats.map { it.sectorNumber })
        assertEquals(10, plan.estimatedMinutes)
    }

    @Test fun quickNeverExceedsThreeBeatsEvenWhenShort() {
        val shortQueue = queue.map { it.copy(estimatedMinutes = 1) }
        val plan = SessionLengthPlanner.plan(SessionLength.QUICK, shortQueue, emptyList())
        assertEquals(3, plan.beats.size)
        assertEquals(listOf("listen", "blue", "srs"), plan.beats.map { it.id })
        assertTrue(plan.beats.any(SessionLengthPlanner::isDueReviewBeat))
    }

    @Test fun quickPullsTheDueReviewBeatFromAvailableWhenTheQueueHasNone() {
        val noReview = queue.filter { it.id != "srs" }
        val dueOnlyAvailable = beat("srs2", DailyBeatType.SRS_VOCAB_BURST, 3, 0.2f, SessionPhase.RETAIN, dueReview = true)
        val plan = SessionLengthPlanner.plan(SessionLength.QUICK, noReview, listOf(dueOnlyAvailable))
        assertTrue(plan.beats.any { it.id == "srs2" })
        assertEquals("srs2", plan.beats.last().id)
        assertTrue(plan.beats.size <= SessionLengthPlanner.QUICK_MAX_BEATS)
    }

    @Test fun quickWithoutAnyDueReviewStillKeepsTheTwoOrThreeBestBeats() {
        val noReview = queue.filter { it.id != "srs" }
        val plan = SessionLengthPlanner.plan(SessionLength.QUICK, noReview, emptyList())
        assertTrue(plan.beats.size in 2..3)
        assertEquals("listen", plan.beats.first().id)
    }

    @Test fun quickNeverCreatesBeatsOrTypesOutsideTheOptimizersCandidates() {
        val plan = SessionLengthPlanner.plan(SessionLength.QUICK, queue, queue)
        val allowed = queue.map { it.id }.toSet()
        assertTrue(plan.beats.all { it.id in allowed })
    }

    @Test fun longAppendsOnlyAvailableBeatsOfNewTypesBestFirstAndKeepsRetainLast() {
        val available = queue + listOf(
            beat("media", DailyBeatType.NATIVE_MEDIA_IMMERSION, 8, 5f, SessionPhase.LISTEN),
            beat("transfer", DailyBeatType.LIVE_TACTICAL_TRANSFER, 6, 2f, SessionPhase.PRODUCE),
            beat("speak2", DailyBeatType.SPONTANEOUS_SPEAKING, 4, 9f, SessionPhase.PRODUCE) // type already in queue
        )
        val plan = SessionLengthPlanner.plan(SessionLength.LONG, queue, available)
        assertTrue(plan.changed)
        val ids = plan.beats.map { it.id }
        assertTrue("media" in ids && "transfer" in ids)
        assertFalse("speak2" in ids)
        assertEquals("srs", ids.last()) // Behalten stays last
        assertEquals((1..plan.beats.size).toList(), plan.beats.map { it.sectorNumber })
        assertTrue(plan.estimatedMinutes > 24)
        // No beat type that the optimizer did not offer.
        assertTrue(plan.beats.all { b -> available.any { it.id == b.id } })
    }

    @Test fun longRespectsTheExtraMinuteCapAndTheBeatCap() {
        val available = queue + listOf(
            beat("m1", DailyBeatType.NATIVE_MEDIA_IMMERSION, 12, 5f),
            beat("t1", DailyBeatType.LIVE_TACTICAL_TRANSFER, 12, 4f),
            beat("d1", DailyBeatType.DELAYED_TRANSFER, 12, 3f),
            beat("p1", DailyBeatType.ADAPTIVE_PRODUCTION, 1, 2f)
        )
        val plan = SessionLengthPlanner.plan(SessionLength.LONG, queue, available)
        val extras = plan.beats.filter { b -> queue.none { it.id == b.id } }
        assertTrue(extras.size <= SessionLengthPlanner.LONG_EXTRA_MAX_BEATS)
        assertTrue(extras.sumOf { it.estimatedMinutes } <= SessionLengthPlanner.LONG_EXTRA_MINUTE_CAP)
    }

    @Test fun longWithNothingToAddSaysSoAndReturnsTheQueue() {
        val plan = SessionLengthPlanner.plan(SessionLength.LONG, queue, queue)
        assertFalse(plan.changed)
        assertEquals(queue, plan.beats)
        assertEquals("Heute gibt es keine weiteren passenden Schritte.", plan.noteDe)
    }

    @Test fun aConnectedLessonIsNeverTrimmedOrExtended() {
        val locked = queue + beat("lesson", DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, 5, 1f, lesson = "L1")
        listOf(SessionLength.QUICK, SessionLength.LONG).forEach { length ->
            val plan = SessionLengthPlanner.plan(length, locked, queue)
            assertFalse(plan.changed)
            assertEquals(locked, plan.beats)
        }
    }

    @Test fun emptyQueueStaysEmpty() {
        assertTrue(SessionLengthPlanner.plan(SessionLength.QUICK, emptyList(), queue).beats.isEmpty())
        assertTrue(SessionLengthPlanner.plan(SessionLength.LONG, emptyList(), queue).beats.isEmpty())
    }

    @Test fun lengthIdsRoundTripAndUnknownFallsBackToStandard() {
        SessionLength.entries.forEach { assertEquals(it, SessionLength.fromId(it.id)) }
        assertEquals(SessionLength.STANDARD, SessionLength.fromId("nonsense"))
        assertEquals(SessionLength.STANDARD, SessionLength.fromId(null))
        assertEquals("Kurz", SessionLength.QUICK.labelDe)
    }

    @Test
    fun durationAppliesOnlyToStandardAndIsClamped() {
        assertEquals(25, SessionLengthPlanner.durationToApply(SessionLength.STANDARD, 25))
        assertEquals(60, SessionLengthPlanner.durationToApply(SessionLength.STANDARD, 90))
        assertEquals(5, SessionLengthPlanner.durationToApply(SessionLength.STANDARD, 1))
        assertEquals(null, SessionLengthPlanner.durationToApply(SessionLength.QUICK, 25))
        assertEquals(null, SessionLengthPlanner.durationToApply(SessionLength.LONG, 25))
    }

    @Test
    fun seedFollowsStoredGoalNotPlanTotal() {
        val options = listOf(15, 25, 35, 45, 60)
        assertEquals(25, SessionLengthPlanner.seedDuration(options, goalMinutes = 25, fallbackMinutes = 19))
        assertEquals(15, SessionLengthPlanner.seedDuration(options, goalMinutes = 20, fallbackMinutes = 60))
        assertEquals(45, SessionLengthPlanner.seedDuration(options, goalMinutes = 0, fallbackMinutes = 45))
    }

    @Test
    fun `labels show the real estimate not a promised length`() {
        assertEquals("Kurz · ca. 7 Min", SessionLength.QUICK.labelWithEstimate(7))
        assertEquals("Standard · ca. 25 Min", SessionLength.STANDARD.labelWithEstimate(25))
        assertEquals("Kurz", SessionLength.QUICK.labelWithEstimate(null))
        assertEquals("Lang", SessionLength.LONG.labelWithEstimate(0))
    }
}
