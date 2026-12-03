package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.CognitiveLoadLevel
import com.example.domain.engine.ContextTrack
import com.example.domain.engine.ControllerStrategyMode
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.engine.SessionContentEntry
import com.example.domain.engine.SessionVarietyLog
import com.example.domain.engine.SessionWildcard
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.WritingPromptSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026, Instinct — session variety guard (owner direction: same-shape
 * sessions feel repetitive).
 *
 * Pins:
 *  - the rolling content log records beat type, topic id and item id per played
 *    beat (no personal data), prunes to 21 days and caps its size
 *  - formats/topics/items played in the last 3 days count as "seen"; older ones
 *    are fresh again
 *  - the optimizer's novelty bonus rewards only unseen formats/topics and stays
 *    bounded below the mistake-repair weight
 *  - finished reading/listening anchors leave the anchor pool until it is used
 *    up, then the full pool returns
 *  - one rotating wildcard slot per day, deterministic and cycling all four
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class SessionVarietyTest {

    // ---- SessionVarietyLog ----

    @Test
    fun logRecordsPrunesAndCaps() {
        val today = 100L
        val old = SessionContentEntry(today - SessionVarietyLog.RETENTION_DAYS - 1, "SRS_VOCAB_BURST", "t0", "i0")
        val fresh = SessionContentEntry(today - 2, "BLIND_LISTENING_SCENE", "t1", "i1")
        val added = SessionContentEntry(today, "ADAPTIVE_PROBE_BURST", "t2", "i2")
        val merged = SessionVarietyLog.record(listOf(old, fresh), listOf(added), today)
        assertEquals(listOf(fresh, added), merged)

        val huge = (1..(SessionVarietyLog.MAX_ENTRIES + 50)).map {
            SessionContentEntry(today, "TYPE_$it", "t", "i$it")
        }
        val capped = SessionVarietyLog.record(emptyList(), huge, today)
        assertEquals(SessionVarietyLog.MAX_ENTRIES, capped.size)
        // The cap keeps the newest entries.
        assertEquals("i${SessionVarietyLog.MAX_ENTRIES + 50}", capped.last().itemId)
    }

    @Test
    fun noveltyWindowIsThreeDaysIncludingToday() {
        val today = 100L
        val log = listOf(
            SessionContentEntry(today, "TODAY_TYPE", "topic_today", "i1"),
            SessionContentEntry(today - 2, "RECENT_TYPE", "topic_recent", "i2"),
            SessionContentEntry(today - 3, "STALE_TYPE", "topic_stale", "i3")
        )
        assertEquals(setOf("TODAY_TYPE", "RECENT_TYPE"), SessionVarietyLog.recentFormats(log, today))
        assertEquals(setOf("topic_today", "topic_recent"), SessionVarietyLog.recentTopics(log, today))
        assertEquals(setOf("i1", "i2"), SessionVarietyLog.recentItems(log, today))
    }

    @Test
    fun usedAnchorIdsCoverTheWholeRetentionWindow() {
        val today = 100L
        val log = listOf(
            SessionContentEntry(today - 20, "TYPE", "anchor_old", "i1"),
            SessionContentEntry(today, "TYPE", "", "i2")
        )
        assertEquals(setOf("anchor_old"), SessionVarietyLog.usedAnchorIds(log))
    }

    @Test
    fun wildcardRotatesDailyAndIsDeterministic() {
        val picks = (0..7L).map { SessionVarietyLog.wildcardForDay(10_000L + it) }
        // Four consecutive days cover all four formats.
        assertEquals(
            SessionWildcard.entries.toSet(),
            picks.take(4).toSet()
        )
        // The cycle repeats every four days, and the same day always picks the same slot.
        assertEquals(picks[0], picks[4])
        assertEquals(SessionVarietyLog.wildcardForDay(10_000L), picks[0])
        // Negative epoch days (clock skew) still resolve to a valid slot.
        assertTrue(SessionVarietyLog.wildcardForDay(-3L) in SessionWildcard.entries)
    }

    // ---- Novelty bonus (pure function) ----

    @Test
    fun noveltyBonusRewardsOnlyUnseenFormatsAndTopics() {
        val seenFormats = setOf("SRS_VOCAB_BURST")
        val seenTopics = setOf("rp_used")
        // Nothing seen recently: no history, no bonus (legacy behavior).
        assertEquals(0f, StintSequenceOptimizer.noveltyBonus("SRS_VOCAB_BURST", "rp_used", emptySet(), emptySet()))
        // Seen format and topic: no bonus.
        assertEquals(0f, StintSequenceOptimizer.noveltyBonus("SRS_VOCAB_BURST", "rp_used", seenFormats, seenTopics))
        // Fresh format only.
        assertEquals(1.5f, StintSequenceOptimizer.noveltyBonus("BLIND_LISTENING_SCENE", "rp_used", seenFormats, seenTopics))
        // Fresh topic only.
        assertEquals(1.0f, StintSequenceOptimizer.noveltyBonus("SRS_VOCAB_BURST", "rp_fresh", seenFormats, seenTopics))
        // Both fresh: bounded sum, still far below one mistake-repair weight (4.0).
        assertEquals(2.5f, StintSequenceOptimizer.noveltyBonus("BLIND_LISTENING_SCENE", "rp_fresh", seenFormats, seenTopics))
        // A beat without a topic source earns no topic bonus.
        assertEquals(1.5f, StintSequenceOptimizer.noveltyBonus("BLIND_LISTENING_SCENE", null, seenFormats, seenTopics))
    }

    // ---- Anchor pool exclusion through the real optimizer ----

    private fun snapshot(pillar: C1Pillar, mastery: Float = 70f) = PillarDiagnosticSnapshot(
        pillar = pillar, mastery = mastery, confidenceSigma = 8f, roiScore = 40f,
        roiSharePercent = 16, targetDifficultyTier = 2, isParetoVital20 = false,
        urgencyScore = 20f, statusTag = PillarStatusTag.DEVELOPING, attemptsCount = 12,
        accuracyPercent = mastery.toInt(), visualSlidesCompleted = 2,
        unresolvedMistakesCount = 0, aiSlidesAddedCount = 0, calibrationSweep = null
    )

    private fun passage(id: String, title: String, domain: String) = C1ReadingPassage(
        id = id, domain = domain, textType = "Kommentar", cefrLevel = "C1", wordCount = 420,
        source = "Testquelle $domain", title = title,
        text = "Ausführlicher C1-Text zu $title mit These, Belegen und Implikaturen für den Lernzweck.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung"),
            ReadingComprehensionTask("INFER", "Welche Haltung wird implizit vertreten?", listOf("A", "B", "C", "D"), 1, "Erklärung")
        )
    )

    private fun mission(id: String, pillar: C1Pillar) = AuthenticListeningMission(
        id = id, title = "Podcast $id", sourceName = "Deutschlandfunk", sourceType = "PODCAST",
        authenticityVerified = true, podcastFeedId = "dlf_der_tag", externalUrl = "https://www.deutschlandfunk.de/",
        audioUrl = "", segmentStartSec = 30, segmentEndSec = 150,
        contextTrack = ContextTrack.GENERAL, mappedPillar = pillar, difficulty = "C1.1",
        goetheExamPartTag = "", listeningMissionDe = "Hauptaussage und Belege erkennen",
        keyCollocationsToCatch = listOf("auf einen gemeinsamen Nenner kommen", "langfristig angelegte Investitionen"),
        spokenFeaturesNoteDe = "Natürliches Tempo", comprehensionProbes = listOf(quiz("pq_$id", pillar)),
        speakingReactionPromptDe = "Reagiere auf die gehörte Position.",
        writingTransferPromptDe = "Verfasse einen Kommentar dazu.",
        transcriptDe = List(120) { "Das Beitragswort $it erläutert die Zusammenhänge ausführlich und differenziert." }.joinToString(" "),
        transcriptEn = "", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )

    private fun quiz(id: String, pillar: C1Pillar) = C1QuizItem(
        id = id, pillar = pillar, difficulty = 2, archetype = ErrorArchetype.MOOD_MODALITY,
        promptDe = "Frage $id", contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"), correctIndex = 0,
        visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle"
    )

    private fun srs(id: String, pillar: C1Pillar) = PrioritizedSrsCard(
        card = C1VocabCard(
            id = id, pillar = pillar, expression = "Ausdruck $id", grammarTag = "Verb+Akk",
            register = "formell", meaningEn = "meaning", exampleDe = "Beispielsatz $id",
            trapWarning = "Tücke", visualHint = "Hinweis", diagramType = VisualDiagramType.COLLOCATION_NETWORK
        ),
        state = SrsCardStateEntity(cardId = id, stabilityDays = 4f, difficulty = 5f,
            repetitions = 3, lapses = 1, nextReviewAt = 1_000L, lastQuality = 2),
        isDue = true, retrievabilityPercent = 70, roiScore = 30f, priorityScore = 25f, controllerTag = "Fällig"
    )

    private fun writing(id: String) = WritingPromptSpec(
        id = id, goethePart = "Schreiben T2", topic = "Fernstudium",
        promptDe = "Erörtern Sie die Frage ausführlich.", requiredRegister = "formell",
        minWords = 250, targetCollocations = emptyList(), trapCollocations = emptyList(),
        modelResponse = "Muster", rubricVersion = "v1", contextTrack = ContextTrack.GENERAL, difficulty = "C1"
    )

    private fun mediation(id: String) = MediationScenarioItem(
        id = id, title = "Sprachmittlung", mediationType = "summary",
        sourceMaterial = "Quelltext", recipientContext = "formelle E-Mail",
        criticalPitfallsToAvoid = listOf("Wörtlich übersetzen"),
        targetReformulationModel = "Präzise, adressatengerechte Wiedergabe"
    )

    private fun planWithAnchors(usedAnchorIds: Set<String>) =
        StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = 60,
            calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it) },
            unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
            dominantError = null,
            cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
            translationRiskDetected = false,
            strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            prioritizedPersonalized = emptyList(),
            prioritizedRepoUnits = emptyList(),
            orderedSrs = listOf(srs("v1", C1Pillar.NOMINALISIERUNG)),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(),
            mediationList = listOf(mediation("med1")),
            selectedTrack = ContextTrack.GENERAL,
            stintOffset = 0,
            declaredInterestTopics = setOf("Technologie"),
            writingPrompts = listOf(writing("w1")),
            readingPassages = listOf(
                passage("rp_tech", "KI in der Medizin", "Technologie"),
                passage("rp_pol", "Kommunalpolitik im Wandel", "Politik")
            ),
            authenticListeningMissions = listOf(mission("am1", C1Pillar.RHETORIK)),
            usedAnchorIds = usedAnchorIds,
            todayEpochDay = 20_000L
        )

    @Test
    fun finishedAnchorLeavesThePoolUntilItIsUsedUp() {
        // Interest ranking prefers the technology passage when nothing was used.
        val fresh = planWithAnchors(emptySet())
        assertEquals("rp_tech", fresh.anchorId)

        // Once that anchor is finished, the remaining pool leads.
        val rotated = planWithAnchors(setOf("rp_tech"))
        assertEquals("rp_pol", rotated.anchorId)

        // When every anchor is used up, the full pool returns instead of an
        // unanchored session.
        val exhausted = planWithAnchors(setOf("rp_tech", "rp_pol"))
        assertTrue(exhausted.anchorId in setOf("rp_tech", "rp_pol"))
    }

    @Test
    fun blueprintCarriesTheDailyWildcard() {
        val day = 20_000L
        val blueprint = com.example.domain.engine.DailySessionPlanner.build(
            topic = "Künstliche Intelligenz",
            anchorId = "article-42",
            anchorType = "C1ReadingPassage",
            input = com.example.domain.engine.PlannerInput(epochDay = day)
        )
        assertEquals(SessionVarietyLog.wildcardForDay(day), blueprint.wildcard)
        val nextDay = com.example.domain.engine.DailySessionPlanner.build(
            topic = "Künstliche Intelligenz",
            anchorId = "article-42",
            anchorType = "C1ReadingPassage",
            input = com.example.domain.engine.PlannerInput(epochDay = day + 1)
        )
        assertNotEquals(blueprint.wildcard, nextDay.wildcard)
    }
}
