package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.SkillAbilityEstimator.Observation
import com.example.domain.model.C1SkillDomain
import com.example.domain.weeklyletter.WeeklyRecapComposer
import com.example.domain.weeklyletter.WeeklyRecapComposer.FastSpeechAttempt
import com.example.domain.weeklyletter.WeeklyRecapComposer.Move
import com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapComposerTest {
    private val day = 86_400_000L
    private val now = 1_000L * day + 12 * 3_600_000L
    private val weekStart = (now / day - 6) * day

    private fun obs(skill: C1SkillDomain, score: Int, at: Long) = Observation(skill, score, 1f, at, "QUIZ", "rule-v1")

    private fun mistake(key: String, occ: Int, resolved: Boolean, passes: Int, seen: Long) = MistakeLedgerEntity(
        mistakeKey = key, sourceItemId = key, pillarId = "p", archetypeId = "a", contextSnippet = "",
        wrongChoice = "w", correctForm = "r", explanationDe = "", occurrences = occ, remediationPasses = passes,
        isResolved = resolved, lastSeenAt = seen,
    )

    @Test
    fun clearGainIsUpAndEarnsMilestone() {
        val old = (1..8).map { obs(C1SkillDomain.LISTENING, 50, weekStart - it * day) }
        val fresh = (1..8).map { obs(C1SkillDomain.LISTENING, 85, weekStart + it * 3_600_000L) }
        val recap = WeeklyRecapComposer.compose(old + fresh, emptyList(), emptyList(), emptyList(), weekStart, now)
        val listening = recap.skills.single { it.skill == C1SkillDomain.LISTENING }
        assertEquals(Move.UP, listening.move)
        assertTrue(recap.milestones.any { it.id == "skill_up_listening" })
    }

    @Test
    fun fewNewResultsAreNeverClaimedAsProgress() {
        val old = (1..8).map { obs(C1SkillDomain.SPEAKING, 50, weekStart - it * day) }
        val fresh = listOf(obs(C1SkillDomain.SPEAKING, 95, weekStart + day), obs(C1SkillDomain.SPEAKING, 95, weekStart + 2 * day))
        val recap = WeeklyRecapComposer.compose(old + fresh, emptyList(), emptyList(), emptyList(), weekStart, now)
        assertEquals(Move.NOISE, recap.skills.single().move)
        assertTrue(recap.milestones.none { it.id.startsWith("skill_") })
    }

    @Test
    fun speakingAndListeningLead() {
        val o = listOf(C1SkillDomain.GRAMMAR, C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING)
            .map { obs(it, 60, weekStart + day) }
        val skills = WeeklyRecapComposer.compose(o, emptyList(), emptyList(), emptyList(), weekStart, now).skills
        assertEquals(listOf(C1SkillDomain.SPEAKING, C1SkillDomain.LISTENING, C1SkillDomain.GRAMMAR), skills.map { it.skill })
        assertTrue(skills.all { it.move == Move.FIRST })
    }

    @Test
    fun fastSpeechCountsOnlyPerfectLinesAtFullSpeed() {
        val attempts = (1..5).map { FastSpeechAttempt(weekStart + it * day / 2, 1.0f, 6, 6) } +
            FastSpeechAttempt(weekStart + day, 0.75f, 6, 6) +
            FastSpeechAttempt(weekStart + day, 1.25f, 3, 6) +
            FastSpeechAttempt(weekStart - 2 * day, 1.0f, 2, 6)
        val f = WeeklyRecapComposer.fastSpeechWeek(attempts, weekStart, now)
        assertEquals(7, f.lines)
        assertEquals(5, f.perfectAtFullSpeed)
        assertEquals(33, f.previousWeekPercent)
        val m = WeeklyRecapComposer.milestones(emptyList(), f, WeeklyRecapComposer.PhraseWeek(0, 0, 0), WeeklyRecapComposer.MistakeWeek(0, 0, 0))
        assertEquals(listOf("fast_speech_5"), m.map { it.id })
    }

    @Test
    fun phraseMasteredOnlyOnItsThirdUseDayThisWeek() {
        val ws = weekStart / day
        val p = WeeklyRecapComposer.phraseWeek(
            listOf(PhraseUse(3, ws + 1), PhraseUse(3, ws - 3), PhraseUse(4, ws + 2), PhraseUse(2, ws + 1), PhraseUse(0, -1)),
            ws,
        )
        assertEquals(1, p.newlyMastered)
        assertEquals(3, p.totalMastered)
        assertEquals(1, p.inProgress)
    }

    @Test
    fun recurringMistakesFixedVersusBack() {
        val ledger = listOf(
            mistake("fixed", 3, true, 2, weekStart + day),
            mistake("back", 2, false, 0, weekStart + day),
            mistake("repairing", 2, false, 1, weekStart + day),
            mistake("once", 1, true, 1, weekStart + day),
            mistake("oldFix", 2, true, 2, weekStart - day),
        )
        val m = WeeklyRecapComposer.mistakeWeek(ledger, weekStart)
        assertEquals(1, m.recurringFixedThisWeek)
        assertEquals(1, m.recurringBackThisWeek)
        assertEquals(2, m.recurringOpen)
        assertFalse(m.shrinking)
    }

    @Test
    fun emptyWeekIsHonest() {
        val recap = WeeklyRecapComposer.compose(emptyList(), emptyList(), emptyList(), emptyList(), weekStart, now)
        assertTrue(recap.noEvidence)
        assertTrue(recap.milestones.isEmpty())
        assertNull(recap.fastSpeech.wordsUnderstoodPercent)
    }

    @Test
    fun invalidAttemptsAndTheUtcDayStraddlingTheWeekCannotEarnEvidence() {
        val start = weekStart - 3_600_000 // Local Monday is 23:00 Sunday UTC.
        val previous = start - 7 * day - 3_600_000 // Previous local Monday was an hour earlier in UTC.
        val attempts = listOf(
            FastSpeechAttempt(start + 1000, 1f, 5, 5),
            FastSpeechAttempt(start + 1000, Float.NaN, 5, 5),
            FastSpeechAttempt(start + 1000, 1f, 7, 5),
            FastSpeechAttempt(now + 1, 1f, 5, 5),
            FastSpeechAttempt(previous + 1000, 1f, 2, 5),
            FastSpeechAttempt(previous - 1000, 1f, 5, 5),
        )
        val recap = WeeklyRecapComposer.compose(emptyList(), attempts,
            listOf(PhraseUse(3, start / day), PhraseUse(3, weekStart / day), PhraseUse(3, now / day + 1)),
            listOf(mistake("future", 2, true, 3, now + 1)), start, now, previousWeekStartMs = previous)
        assertEquals(1, recap.fastSpeech.lines)
        assertEquals(40, recap.fastSpeech.previousWeekPercent)
        assertEquals(1, recap.phrases.newlyMastered)
        assertEquals(2, recap.phrases.totalMastered)
        assertEquals(0, recap.mistakes.recurringFixedThisWeek)
        assertNull(FastSpeechLog.decode("123,1.0,8,7"))
        assertNull(AlltagUseReader.decode("5,3,broken,20000,20001"))
    }

    @Test
    fun logRoundTrips() {
        val a = FastSpeechAttempt(123L, 1.25f, 4, 7)
        assertEquals(a, FastSpeechLog.decode(FastSpeechLog.encode(a)))
        assertNull(FastSpeechLog.decode("garbage"))
        assertEquals(PhraseUse(3, 20_000L), AlltagUseReader.decode("5,3,20001,20000"))
    }
}
