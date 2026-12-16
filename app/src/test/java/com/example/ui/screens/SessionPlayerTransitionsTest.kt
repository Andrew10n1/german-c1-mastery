package com.example.ui.screens

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ContextTrack
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSceneType
import com.example.domain.model.VisualSlide
import com.example.ui.sound.FocusStageSoundManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionPlayerTransitionsTest {
    @Test fun `ambience cue follows the visual scene`() {
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_PLATZ,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.TOWN_HALL)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_UNI,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.ACADEMIC_PODIUM)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_KANTINE,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.MULTI_SPEAKER_TABLE)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_BUERO,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.WAVEFORM_RADAR)
        )
        assertNull(SessionPlayerTransitions.ambienceCueFor(null))
    }

    @Test fun `pilot resume stage is coerced and initial stage wins`() {
        assertEquals(0, SessionPlayerTransitions.resolvePilotStage(null, null, true))
        assertEquals(1, SessionPlayerTransitions.resolvePilotStage(null, null, false))
        assertEquals(3, SessionPlayerTransitions.resolvePilotStage(null, 3, true))
        assertEquals(1, SessionPlayerTransitions.resolvePilotStage(null, 0, true))
        assertEquals(2, SessionPlayerTransitions.resolvePilotStage(2, 5, true))
    }

    // --- coverHeroSentence (29 Nov 2026, weakness-led session cover) ---

    @Test fun `cover hero is the module first slide micro-example when the beat has no own text`() {
        val beat = coverBeat()
        assertEquals(
            "Die Reform hätte längst kommen müssen.",
            SessionPlayerTransitions.coverHeroSentence(
                beat,
                coverModule(microExampleDe = "Die Reform hätte längst kommen müssen.")
            )
        )
    }

    @Test fun `cover hero prefers the beat passage over a pillar-matched module`() {
        val beat = coverBeat(
            passage = coverPassage("Erster Satz des Textes. Zweiter Satz folgt."),
            mission = coverMission("Höre genau hin und notiere die Kernaussage.")
        )
        assertEquals(
            "Erster Satz des Textes.",
            SessionPlayerTransitions.coverHeroSentence(
                beat,
                coverModule(microExampleDe = "Die Reform hätte längst kommen müssen.")
            )
        )
    }

    @Test fun `cover hero falls back to the module german subtitle`() {
        val beat = coverBeat()
        assertEquals(
            "Konjunktiv II: Wünsche und Hypothesen",
            SessionPlayerTransitions.coverHeroSentence(
                beat,
                coverModule(microExampleDe = "  ", germanSubtitle = "Konjunktiv II: Wünsche und Hypothesen")
            )
        )
    }

    @Test fun `cover hero falls back to the module subtitle when the deck is empty`() {
        val beat = coverBeat()
        assertEquals(
            "Konjunktiv II: Wünsche und Hypothesen",
            SessionPlayerTransitions.coverHeroSentence(
                beat,
                coverModule(
                    microExampleDe = "Die Reform hätte längst kommen müssen.",
                    germanSubtitle = "Konjunktiv II: Wünsche und Hypothesen",
                    slides = emptyList()
                )
            )
        )
    }

    @Test fun `cover hero is the reading passage first sentence`() {
        val beat = coverBeat(
            passage = coverPassage("Die Energiewende verändert den Alltag. Danach wird es konkret.")
        )
        assertEquals(
            "Die Energiewende verändert den Alltag.",
            SessionPlayerTransitions.coverHeroSentence(beat, null)
        )
    }

    @Test fun `cover hero does not cut the first sentence at an abbreviation`() {
        val beat = coverBeat(
            passage = coverPassage("Die Debatte, z. B. in den Medien, dreht sich um Klarheit. Weiter geht es um Tempo.")
        )
        assertEquals(
            "Die Debatte, z. B. in den Medien, dreht sich um Klarheit.",
            SessionPlayerTransitions.coverHeroSentence(beat, null)
        )
    }

    @Test fun `cover hero is the listening mission without module or passage`() {
        val beat = coverBeat(
            mission = coverMission("Höre genau hin und notiere die Kernaussage.")
        )
        assertEquals(
            "Höre genau hin und notiere die Kernaussage.",
            SessionPlayerTransitions.coverHeroSentence(beat, null)
        )
    }

    @Test fun `cover hero cold start falls back to the beat title`() {
        val beat = coverBeat()
        assertEquals(
            "Leseverstehen: Die Energiewende",
            SessionPlayerTransitions.coverHeroSentence(beat, null)
        )
    }

    @Test fun `cover hero blank title falls back to the session objective`() {
        val beat = coverBeat(title = "  ", objective = "Heute schärfst du dein Leseverstehen.")
        assertEquals(
            "Heute schärfst du dein Leseverstehen.",
            SessionPlayerTransitions.coverHeroSentence(beat, null)
        )
    }

    @Test fun `a reading-labelled probe with a bundled deck does not promise the source of a later step`() {
        val inherited = "Verstehe die aktuelle Folge aus einer authentischen Quelle."
        val fallback = coverBeat(objective = inherited).copy(
            beatType = DailyBeatType.ADAPTIVE_PROBE_BURST,
            sessionAnchorId = "source-anchor"
        )
        assertEquals("Grammatik: Konjunktiv", SessionStepTitles.dailyCover(fallback))
        assertEquals(null, SessionPlayerTransitions.visibleBeatObjective(fallback))
        assertEquals("Du übst mit den Grammatikkarten zu Konjunktiv.", SessionPlayerTransitions.visibleBeatReason(fallback))
        val realPassage = fallback.copy(readingPassage = coverPassage("Ein echter Text. Nächster Satz."))
        assertEquals("Leseverstehen: Die Energiewende", SessionStepTitles.dailyCover(realPassage))
        assertEquals(inherited, SessionPlayerTransitions.visibleBeatObjective(realPassage.copy(sourceLinkedAnchorId = "source-anchor")))
    }

    @Test fun `bundled pragmatic checkpoint previews its question not the slide example`() {
        val beat = coverBeat().copy(beatType = DailyBeatType.ADAPTIVE_PROBE_BURST)
        val module = coverModule(microExampleDe = "Ein anderes Thema.")
        val prompt = "Wie reagieren Sie auf eine Unterbrechung?"
        val withCheckpoint = module.copy(slides = listOf(module.slides.first().copy(
            checkpoint = com.example.domain.model.SlideCheckpoint(
                prompt = prompt,
                options = listOf("A", "B", "C"),
                correctIndex = 0,
                feedback = "Ein begründeter Hinweis.",
                assessedSkill = com.example.domain.model.C1SkillDomain.PRAGMATICS
            )
        )))
        assertEquals(prompt, SessionPlayerTransitions.coverHeroSentence(beat, withCheckpoint))
    }

    private fun coverBeat(
        title: String = "Leseverstehen: Die Energiewende",
        objective: String? = "Heute schärfst du dein Leseverstehen.",
        passage: C1ReadingPassage? = null,
        mission: AuthenticListeningMission? = null
    ) = DailySessionBeat(
        id = "beat-1",
        sectorNumber = 1,
        beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
        title = title,
        controllerReason = "Weil dein letzter Text hier hängen blieb.",
        estimatedMinutes = 5,
        targetPillar = C1Pillar.KONJUNKTIV,
        sessionObjectiveDe = objective,
        readingPassage = passage,
        authenticListeningMission = mission
    )

    private fun coverModule(
        microExampleDe: String = "Die Reform hätte längst kommen müssen.",
        germanSubtitle: String = "Konjunktiv II: Wünsche und Hypothesen",
        slides: List<VisualSlide>? = null
    ) = VisualLessonModule(
        id = "mod-1",
        pillar = C1Pillar.KONJUNKTIV,
        title = "Konjunktiv II",
        germanSubtitle = germanSubtitle,
        estimatedMinutes = 5,
        keyVisualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        slides = slides ?: listOf(
            VisualSlide(
                id = "slide-1",
                pillar = C1Pillar.KONJUNKTIV,
                slideIndex = 0,
                totalSlides = 4,
                headline = "Wunsch und Wirklichkeit",
                subheadline = "Was wäre, wenn …",
                diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM,
                formulaBefore = "Es ist zu spät.",
                formulaAfter = "Wäre es nicht zu spät, …",
                highlightRule = "Konjunktiv II markiert das Irreale.",
                keyInsight = "Hypothesen stehen im Konjunktiv II.",
                microExampleDe = microExampleDe,
                microExampleGloss = "The reform should have come long ago.",
                commonTrap = "Indikativ statt Konjunktiv."
            )
        )
    )

    private fun coverPassage(text: String) = C1ReadingPassage(
        id = "passage-1",
        domain = "Gesellschaft",
        textType = "Kommentar",
        cefrLevel = "C1",
        wordCount = 120,
        source = "Quelle",
        title = "Die Energiewende",
        text = text,
        comprehensionTasks = emptyList()
    )

    private fun coverMission(listeningMissionDe: String) = AuthenticListeningMission(
        id = "mission-1",
        title = "Hörmission",
        sourceName = "Quelle",
        sourceType = "Podcast",
        podcastFeedId = "feed",
        externalUrl = "https://example.invalid/episode",
        audioUrl = "https://example.invalid/audio.mp3",
        segmentStartSec = 0,
        segmentEndSec = 60,
        contextTrack = ContextTrack.GENERAL,
        mappedPillar = C1Pillar.KONJUNKTIV,
        difficulty = "C1",
        goetheExamPartTag = "",
        listeningMissionDe = listeningMissionDe,
        keyCollocationsToCatch = emptyList(),
        spokenFeaturesNoteDe = "",
        comprehensionProbes = emptyList(),
        speakingReactionPromptDe = "",
        writingTransferPromptDe = "",
        transcriptDe = "",
        transcriptEn = "",
        publishedAt = 0L
    )
}
