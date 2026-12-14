package com.example

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.TempoClipCandidate
import com.example.domain.engine.TempoStepPlanner
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TempoStepPlannerTest {
    private fun clip(i: Int, sps: Double, lines: Int = 5) =
        TempoClipCandidate("c$i", "Show $i", "Folge $i", 150 + i, sps, lines)

    private val clips = (0 until 10).map { clip(it, 4.0 + it * 0.2) }

    private fun beat(
        id: String,
        type: DailyBeatType,
        phase: SessionPhase,
        ev: Float,
        lessonId: String? = null
    ) = DailySessionBeat(
        id = id, sectorNumber = 1, beatType = type, title = id, controllerReason = "t",
        estimatedMinutes = 4, targetPillar = C1Pillar.RHETORIK, evPerMinute = ev,
        sessionPhase = phase, authenticLessonId = lessonId
    )

    private val queue = listOf(
        beat("input", DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, SessionPhase.INPUT, 20f),
        beat("lang1", DailyBeatType.SRS_VOCAB_BURST, SessionPhase.LANGUAGE, 18f),
        beat("lang2", DailyBeatType.SRS_VOCAB_BURST, SessionPhase.LANGUAGE, 9f),
        beat("listen", DailyBeatType.NATIVE_MEDIA_IMMERSION, SessionPhase.LISTEN, 21f),
        beat("prod", DailyBeatType.ADAPTIVE_PRODUCTION, SessionPhase.PRODUCE, 5f)
    )

    private val gap = mapOf(C1SkillDomain.LISTENING to 2.0f)

    @Test fun scheduledOnListeningOrSpeakingGap() {
        assertTrue(TempoStepPlanner.decide(20, gap, emptySet()).scheduled)
        assertTrue(TempoStepPlanner.decide(20, mapOf(C1SkillDomain.SPEAKING to 1.25f), emptySet()).scheduled)
    }

    @Test fun scheduledOnStatedFocusWithoutGap() {
        assertTrue(TempoStepPlanner.decide(20, emptyMap(), setOf(C1SkillDomain.SPEAKING)).scheduled)
    }

    @Test fun notScheduledWithoutWeaknessOrForOtherSkills() {
        assertFalse(TempoStepPlanner.decide(20, emptyMap(), emptySet()).scheduled)
        assertFalse(TempoStepPlanner.decide(20, mapOf(C1SkillDomain.READING to 5f, C1SkillDomain.LISTENING to 1.0f), emptySet()).scheduled)
    }

    @Test fun notScheduledInShortSessionOrWithoutClipsOrWhenCommanderDisabledIt() {
        assertFalse(TempoStepPlanner.decide(TempoStepPlanner.MIN_GOAL_MINUTES - 1, gap, emptySet()).scheduled)
        assertFalse(TempoStepPlanner.decide(20, gap, emptySet(), hasClips = false).scheduled)
        val without = DailyBeatType.entries.toSet() - DailyBeatType.NATIVE_SPEED_ECHO
        assertFalse(TempoStepPlanner.decide(20, gap, emptySet(), commanderEnabled = true, commanderBeatTypes = without).scheduled)
        assertTrue(TempoStepPlanner.decide(20, gap, emptySet(), commanderEnabled = false, commanderBeatTypes = without).scheduled)
    }

    @Test fun biggerGapPicksSlowerClip() {
        val weak = TempoStepPlanner.pickClip(clips, 3.0f, 0)!!
        val mild = TempoStepPlanner.pickClip(clips, 1.25f, 0)!!
        assertTrue(weak.syllablesPerSecond < mild.syllablesPerSecond)
    }

    @Test fun pickRotatesWithOffsetAndIsDeterministic() {
        val a = TempoStepPlanner.pickClip(clips, 2f, 1)
        assertEquals(a, TempoStepPlanner.pickClip(clips, 2f, 1))
        val picked = (0 until 5).map { TempoStepPlanner.pickClip(clips, 2f, it)!!.id }.toSet()
        assertTrue("window rotates across days", picked.size > 1)
    }

    @Test fun clipsWithTooFewLinesAreNeverPicked() {
        assertNull(TempoStepPlanner.pickClip(listOf(clip(1, 5.0, lines = TempoStepPlanner.LINES - 1)), 2f, 0))
        val mixed = listOf(clip(1, 5.0, lines = 1), clip(2, 6.0))
        assertEquals("c2", TempoStepPlanner.pickClip(mixed, 0f, 0)!!.id)
    }

    @Test fun recentClipIsAvoidedWhenAnotherExists() {
        val first = TempoStepPlanner.pickClip(clips, 2f, 0)!!
        assertTrue(TempoStepPlanner.pickClip(clips, 2f, 0, recentIds = setOf(first.id))!!.id != first.id)
        // Everything recent: still returns a clip rather than nothing.
        assertNotNull(TempoStepPlanner.pickClip(clips, 2f, 0, recentIds = clips.map { it.id }.toSet()))
    }

    @Test fun beatIsLabelledAndCarriesClipId() {
        val c = clips[3]
        val b = TempoStepPlanner.buildBeat(c, TempoStepPlanner.decide(20, gap, emptySet()), 7, C1Pillar.RHETORIK)
        assertEquals(DailyBeatType.NATIVE_SPEED_ECHO, b.beatType)
        assertEquals(c.id, b.nativeSpeedClipId)
        assertTrue(b.title.startsWith("Echtes Tempo"))
        assertTrue(b.adaptation!!.modifiedConstraintDe.contains("modellgeschätzt"))
        assertEquals(3, b.estimatedMinutes)
    }

    @Test fun insertReplacesLeastImportantDuplicatePhaseBeatAndKeepsLength() {
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        val out = TempoStepPlanner.insert(queue, tempo)
        assertEquals(queue.size, out.size)
        assertFalse(out.any { it.id == "lang2" })
        assertTrue(out.any { it.beatType == DailyBeatType.NATIVE_SPEED_ECHO })
        // after the last Listen beat
        assertEquals(out.indexOfFirst { it.id == "listen" } + 1, out.indexOfFirst { it.beatType == DailyBeatType.NATIVE_SPEED_ECHO })
        // every loop phase of the queue is still held
        assertEquals(queue.mapNotNull { it.sessionPhase }.toSet(), out.mapNotNull { it.sessionPhase }.toSet())
        assertEquals((1..out.size).toList(), out.map { it.sectorNumber })
    }

    @Test fun insertChoosesAFittingVictimInsteadOfIncreasingTheBudget() {
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        // The cheapest beat by EV/min looks long enough in whole minutes, but is only 100 playable seconds.
        val before = queue.map { if (it.id == "lang2") it.copy(estimatedMinutes = 3, playableDurationSeconds = 100) else it }
        val out = TempoStepPlanner.insert(before, tempo)
        assertTrue(out.any { it.id == "lang2" })
        assertFalse(out.any { it.id == "lang1" })
        assertTrue(out.sumOf { it.estimatedMinutes } <= before.sumOf { it.estimatedMinutes })
        val estimate = com.example.domain.engine.SessionActivityDurationEstimator::estimateSeconds
        assertTrue(out.sumOf(estimate) <= before.sumOf(estimate))
    }

    @Test fun insertLeavesTheQueueAloneWhenNoReplaceableBeatCanCoverTheTime() {
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        val before = queue.map { if (it.sessionPhase == SessionPhase.LANGUAGE) it.copy(estimatedMinutes = 2) else it }
        assertSame(before, TempoStepPlanner.insert(before, tempo))
    }

    @Test fun insertDoesNotReplaceADueReviewBeat() {
        val due = PrioritizedSrsCard(
            card = C1VocabCard(
                id = "fixture", pillar = C1Pillar.RHETORIK, expression = "x", grammarTag = "g", register = "r",
                meaningEn = "m", exampleDe = "e", trapWarning = "t", visualHint = "v",
                diagramType = VisualDiagramType.COLLOCATION_NETWORK
            ),
            state = SrsCardStateEntity("fixture", 4f, 5f, 3, 1, 1_000L, 3),
            isDue = true, roiScore = 1f, priorityScore = 1f, controllerTag = "t"
        )
        val before = queue.map {
            if (it.id == "lang2") it.copy(srsCards = listOf(due), playableDurationSeconds = 180) else it
        }
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        val out = TempoStepPlanner.insert(before, tempo)
        assertTrue(out.any { it.id == "lang2" })
        assertFalse(out.any { it.id == "lang1" })
    }

    @Test fun insertLeavesUrgentBeatsAndLessonsAlone() {
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        val repairOnly = listOf(
            beat("beat_probe_repair_1", DailyBeatType.ADAPTIVE_PROBE_BURST, SessionPhase.RETAIN, 1f),
            beat("beat_probe_repair_2", DailyBeatType.ADAPTIVE_PROBE_BURST, SessionPhase.RETAIN, 1f),
            beat("prod1", DailyBeatType.ADAPTIVE_PRODUCTION, SessionPhase.PRODUCE, 1f),
            beat("prod2", DailyBeatType.ADAPTIVE_PRODUCTION, SessionPhase.PRODUCE, 1f)
        )
        assertSame(repairOnly, TempoStepPlanner.insert(repairOnly, tempo))
        val lesson = queue.map { it.copy(authenticLessonId = "L1") }
        assertSame(lesson, TempoStepPlanner.insert(lesson, tempo))
        val short = queue.take(2)
        assertSame(short, TempoStepPlanner.insert(short, tempo))
    }

    @Test fun insertIsIdempotent() {
        val tempo = TempoStepPlanner.buildBeat(clips[0], TempoStepPlanner.decide(20, gap, emptySet()), 0, C1Pillar.RHETORIK)
        val once = TempoStepPlanner.insert(queue, tempo)
        assertSame(once, TempoStepPlanner.insert(once, tempo))
    }

    @Test fun applyDoesNothingWithoutWeaknessAndSchedulesWithOne() {
        val none = TempoStepPlanner.apply(queue, clips, 20, emptyMap(), emptySet(), 0, C1Pillar.RHETORIK)
        assertSame(queue, none)
        val some = TempoStepPlanner.apply(queue, clips, 20, gap, emptySet(), 0, C1Pillar.RHETORIK)
        assertEquals(1, some.count { it.beatType == DailyBeatType.NATIVE_SPEED_ECHO })
        assertSame(queue, TempoStepPlanner.apply(queue, emptyList(), 20, gap, emptySet(), 0, C1Pillar.RHETORIK))
    }
}
