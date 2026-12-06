package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.example.domain.model.C1Pillar
import org.junit.Test

/**
 * Anchor-first journey composition (§7.9 activity layouts): phase coverage around one
 * anchor, content dependencies between phases, duration calculated from the actual
 * activity configuration, honest underfill, depth adaptation for short and 60-minute
 * sessions, and interruption/resume on the composed queue.
 */
class JourneyComposerTest {

    private fun activity(
        id: String,
        phase: SessionPhase,
        minutes: Int,
        anchorLinked: Boolean = true,
        priority: Int = 0,
        depthMinutes: Map<JourneyDepth, Int> = emptyMap()
    ) = JourneyActivity(id, phase, minutes, anchorLinked, depthMinutes, priority)

    /** A fully stocked 35-minute session: every phase has playable anchor material. */
    private fun fullStock() = listOf(
        activity("discover_prediction", SessionPhase.DISCOVER, 3),
        activity("input_reading", SessionPhase.INPUT, 8),
        activity("language_extraction", SessionPhase.LANGUAGE, 6),
        activity("listen_mission", SessionPhase.LISTEN, 5),
        activity("produce_prompt", SessionPhase.PRODUCE, 7),
        activity("refine_feedback", SessionPhase.REFINE, 4),
        activity("retain_probe", SessionPhase.RETAIN, 2)
    )

    private val fullBudgets = mapOf(
        SessionPhase.DISCOVER to 3,
        SessionPhase.INPUT to 8,
        SessionPhase.LANGUAGE to 6,
        SessionPhase.LISTEN to 5,
        SessionPhase.PRODUCE to 7,
        SessionPhase.REFINE to 4,
        SessionPhase.RETAIN to 2
    )

    @Test
    fun `fully stocked journey covers every phase in loop order around one anchor`() {
        val journey = JourneyComposer.compose(
            anchorId = "rp_psychology_07",
            requestedMinutes = 35,
            budgets = fullBudgets,
            candidates = fullStock()
        )
        assertEquals(SessionPhase.LOOP, journey.phases.map { it.phase })
        assertEquals(SessionPhase.LOOP, journey.coveredPhases)
        assertEquals("rp_psychology_07", journey.anchorId)
        assertEquals(35, journey.actualMinutes)
        assertFalse(journey.underfilled)
        assertEquals(0, journey.shortfallMinutes)
    }

    @Test
    fun `language produce retain and refine need their prerequisite phase`() {
        // No INPUT material: extraction and production have nothing to work from,
        // refine has no produced output and retain has no extracted language.
        val noInput = fullStock().filter { it.phase != SessionPhase.INPUT }
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = fullBudgets, candidates = noInput
        )
        assertEquals(
            listOf(SessionPhase.DISCOVER, SessionPhase.LISTEN),
            journey.coveredPhases
        )
        assertTrue(journey.underfilled)
    }

    @Test
    fun `refine is dropped when produce has no material but retain survives`() {
        val noProduce = fullStock().filter { it.phase != SessionPhase.PRODUCE }
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = fullBudgets, candidates = noProduce
        )
        assertTrue(journey.activitiesOf(SessionPhase.REFINE).isEmpty())
        assertTrue(journey.activitiesOf(SessionPhase.RETAIN).isNotEmpty())
        assertEquals(
            listOf(SessionPhase.DISCOVER, SessionPhase.INPUT, SessionPhase.LANGUAGE,
                SessionPhase.LISTEN, SessionPhase.RETAIN),
            journey.coveredPhases
        )
        // The honest session is 35 minutes minus the missing produce/refine activities.
        assertEquals(35 - 7 - 4, journey.actualMinutes)
    }

    @Test
    fun `duration comes from the selected activity configuration not the phase allocation`() {
        // Budgets promise 35 minutes; the only material that actually exists is one
        // 8-minute input and one 4-minute refine-less language task... language needs
        // input (present), so only these three phases get activities.
        val thin = listOf(
            activity("input_reading", SessionPhase.INPUT, 8),
            activity("language_extraction", SessionPhase.LANGUAGE, 4),
            activity("retain_probe", SessionPhase.RETAIN, 2)
        )
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = fullBudgets, candidates = thin
        )
        assertEquals(8 + 4 + 2, journey.actualMinutes)
        assertEquals(journey.phases.sumOf { it.minutes }, journey.actualMinutes)
        assertTrue(journey.underfilled)
        assertEquals(35 - 14, journey.shortfallMinutes)
    }

    @Test
    fun `underfilled journey reports the honest shorter session`() {
        val journey = JourneyComposer.compose(
            anchorId = "a",
            requestedMinutes = 35,
            budgets = fullBudgets,
            candidates = listOf(activity("input_reading", SessionPhase.INPUT, 8))
        )
        assertEquals(8, journey.actualMinutes)
        assertTrue("a 35-minute request with 8 playable minutes must be marked underfilled",
            journey.underfilled)
        assertEquals(27, journey.shortfallMinutes)
        assertEquals(listOf(SessionPhase.INPUT), journey.coveredPhases)
    }

    @Test
    fun `extra phase activities fill only within the phase budget`() {
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = mapOf(SessionPhase.INPUT to 8, SessionPhase.LANGUAGE to 6),
            candidates = listOf(
                activity("input_reading", SessionPhase.INPUT, 8),
                activity("lang_1", SessionPhase.LANGUAGE, 4),
                activity("lang_2", SessionPhase.LANGUAGE, 4), // 4 + 4 > 6: cut
                activity("lang_3", SessionPhase.LANGUAGE, 2)
            )
        )
        // The first activity always represents the phase, lang_3 fits the remainder.
        assertEquals(listOf("lang_1", "lang_3"),
            journey.activitiesOf(SessionPhase.LANGUAGE).map { it.id })
        // Duration from the configuration: 8 minutes of input + 6 of language.
        assertEquals(14, journey.actualMinutes)
    }

    @Test
    fun `short session picks the compact depth variant`() {
        assertEquals(JourneyDepth.COMPACT, JourneyComposer.depthFor(SessionDuration.QUICK_15))
        assertEquals(JourneyDepth.COMPACT, JourneyComposer.depthFor(SessionDuration.COMPACT_25))
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 15,
            budgets = mapOf(SessionPhase.INPUT to 6, SessionPhase.LISTEN to 9),
            candidates = listOf(
                activity("input_reading", SessionPhase.INPUT, 6),
                activity("listen_excerpt", SessionPhase.LISTEN, 12,
                    depthMinutes = mapOf(
                        JourneyDepth.COMPACT to 3,
                        JourneyDepth.STANDARD to 6,
                        JourneyDepth.DEEP to 8
                    ))
            ),
            depth = JourneyDepth.COMPACT
        )
        // The compact variant of the listening activity fits the shortened budget.
        assertEquals(3, journey.phases.first { it.phase == SessionPhase.LISTEN }.minutes)
        assertEquals(9, journey.actualMinutes)
    }

    @Test
    fun `60 minute session uses deep variants and the scaled phase budgets`() {
        assertEquals(JourneyDepth.DEEP, JourneyComposer.depthFor(SessionDuration.IMMERSION_60))
        val budgets = mapOf(
            SessionPhase.DISCOVER to 5,
            SessionPhase.INPUT to 14,
            SessionPhase.LANGUAGE to 10,
            SessionPhase.LISTEN to 8,
            SessionPhase.PRODUCE to 12,
            SessionPhase.REFINE to 7,
            SessionPhase.RETAIN to 4
        )
        val stocked = listOf(
            activity("discover_prediction", SessionPhase.DISCOVER, 3),
            activity("discover_prediction_deep", SessionPhase.DISCOVER, 2),
            activity("input_reading", SessionPhase.INPUT, 8),
            activity("input_reading_deep", SessionPhase.INPUT, 5,
                depthMinutes = mapOf(JourneyDepth.DEEP to 6)),
            activity("language_extraction", SessionPhase.LANGUAGE, 6),
            activity("language_extraction_deep", SessionPhase.LANGUAGE, 4),
            activity("listen_mission", SessionPhase.LISTEN, 5),
            activity("listen_mission_deep", SessionPhase.LISTEN, 3),
            activity("produce_prompt", SessionPhase.PRODUCE, 7),
            activity("produce_prompt_deep", SessionPhase.PRODUCE, 5),
            activity("refine_feedback", SessionPhase.REFINE, 4),
            activity("refine_feedback_deep", SessionPhase.REFINE, 3),
            activity("retain_probe", SessionPhase.RETAIN, 2),
            activity("retain_probe_deep", SessionPhase.RETAIN, 2)
        )
        val journey = JourneyComposer.compose(
            anchorId = "rp_psychology_07", requestedMinutes = 60,
            budgets = budgets, candidates = stocked,
            depth = JourneyDepth.DEEP
        )
        // The deep variant of the second input activity replaces its base minutes.
        assertEquals(14, journey.phases.first { it.phase == SessionPhase.INPUT }.minutes)
        assertEquals("input_reading_deep",
            journey.activitiesOf(SessionPhase.INPUT).last().id)
        assertEquals(60, journey.actualMinutes)
        assertFalse("a fully stocked hour must not be marked underfilled", journey.underfilled)
        assertEquals(SessionPhase.LOOP, journey.coveredPhases)
    }

    @Test
    fun `anchor-linked activities win a phase over unlinked ones`() {
        val journey = JourneyComposer.compose(
            anchorId = "rp_psychology_07", requestedMinutes = 35,
            budgets = mapOf(SessionPhase.INPUT to 5),
            candidates = listOf(
                activity("generic_quiz", SessionPhase.INPUT, 3, anchorLinked = false, priority = 9),
                activity("anchor_reading", SessionPhase.INPUT, 5, anchorLinked = true)
            )
        )
        assertEquals(listOf("anchor_reading"),
            journey.activitiesOf(SessionPhase.INPUT).map { it.id })
    }

    @Test
    fun `only a beat carrying the selected authentic source is anchor linked`() {
        val passage = com.example.domain.model.C1ReadingPassage(
            id = "reading_anchor",
            domain = "Technologie",
            textType = "Artikel",
            cefrLevel = "C1",
            wordCount = 500,
            source = "Süddeutsche Zeitung",
            title = "Technologie und Alltag",
            text = "Test",
            comprehensionTasks = emptyList()
        )
        val linked = DailySessionBeat(
            id = "reading",
            sectorNumber = 1,
            beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            title = "Reading",
            controllerReason = "test",
            estimatedMinutes = 5,
            targetPillar = C1Pillar.RHETORIK,
            readingPassage = passage
        )
        val unrelated = linked.copy(id = "generic", readingPassage = null)
        assertTrue(StintSequenceOptimizer.isAnchorLinkedTo(linked, "reading_anchor"))
        assertFalse(StintSequenceOptimizer.isAnchorLinkedTo(unrelated, "reading_anchor"))
        assertFalse(StintSequenceOptimizer.isAnchorLinkedTo(linked, "different_anchor"))
        assertFalse(StintSequenceOptimizer.isAnchorLinkedTo(linked, ""))
    }

    @Test
    fun `priority breaks ties within a phase deterministically`() {
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = mapOf(SessionPhase.INPUT to 8, SessionPhase.PRODUCE to 7),
            candidates = listOf(
                activity("input_reading", SessionPhase.INPUT, 8),
                activity("produce_b", SessionPhase.PRODUCE, 4),
                activity("produce_a", SessionPhase.PRODUCE, 3, priority = 5)
            )
        )
        // Priority sets the order; both fit inside the 7-minute budget (3 + 4).
        assertEquals(listOf("produce_a", "produce_b"),
            journey.activitiesOf(SessionPhase.PRODUCE).map { it.id })
    }

    @Test
    fun `interruption mid-journey resumes at the first uncompleted activity the same day`() {
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = fullBudgets, candidates = fullStock()
        )
        val queue = journey.phases.flatMap { it.activities }.map {
            DailySessionBeat(
                id = it.id, sectorNumber = 1, beatType = DailyBeatType.SRS_VOCAB_BURST,
                title = it.id, controllerReason = "journey", estimatedMinutes = it.baseMinutes,
                targetPillar = C1Pillar.NOMINALISIERUNG, sessionPhase = it.phase
            )
        }
        val signature = SessionResumePlanner.queueSignature(queue)
        val today = 21000L
        // The learner finished discover + input, then the app was interrupted.
        val stored = SessionResumePlanner.StoredProgress(
            today, signature,
            setOf("discover_prediction", "input_reading")
        )
        val plan = SessionResumePlanner.plan(stored, queue, today)
        assertEquals(setOf("discover_prediction", "input_reading"), plan.completedBeatIds)
        assertEquals("language_extraction", queue[plan.pinnedBeatIndex].id)
        assertFalse(plan.allCompleted)
    }

    @Test
    fun `resume across days or after regeneration starts fresh not mid-journey`() {
        val journey = JourneyComposer.compose(
            anchorId = "a", requestedMinutes = 35,
            budgets = fullBudgets, candidates = fullStock()
        )
        val queue = journey.phases.flatMap { it.activities }.map {
            DailySessionBeat(
                id = it.id, sectorNumber = 1, beatType = DailyBeatType.SRS_VOCAB_BURST,
                title = it.id, controllerReason = "journey", estimatedMinutes = it.baseMinutes,
                targetPillar = C1Pillar.NOMINALISIERUNG, sessionPhase = it.phase
            )
        }
        val stored = SessionResumePlanner.StoredProgress(
            21000L, SessionResumePlanner.queueSignature(queue),
            setOf("discover_prediction", "input_reading")
        )
        // Next day: progress is never carried into a new session.
        val nextDay = SessionResumePlanner.plan(stored, queue, 21001L)
        assertEquals(emptySet<String>(), nextDay.completedBeatIds)
        assertEquals(0, nextDay.pinnedBeatIndex)
        // Regenerated queue (new anchor) the same day: old positions are stale.
        val regenerated = journey.copy(anchorId = "lm_debate_03").phases
            .flatMap { it.activities }
            .filter { it.phase != SessionPhase.LISTEN }
            .map {
                DailySessionBeat(
                    id = it.id, sectorNumber = 1, beatType = DailyBeatType.SRS_VOCAB_BURST,
                    title = it.id, controllerReason = "journey", estimatedMinutes = it.baseMinutes,
                    targetPillar = C1Pillar.NOMINALISIERUNG, sessionPhase = it.phase
                )
            }
        val regenPlan = SessionResumePlanner.plan(stored, regenerated, 21000L)
        assertEquals(emptySet<String>(), regenPlan.completedBeatIds)
        assertEquals(0, regenPlan.pinnedBeatIndex)
    }
}
