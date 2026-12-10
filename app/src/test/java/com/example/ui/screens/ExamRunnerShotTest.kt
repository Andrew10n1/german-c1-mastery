package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.domain.engine.ExamSimulationEngine as E
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the exam runner on the Hören and Lesen tasks (5 Dec 2026, Instinct).
 * Fixture text is hand-written to match the real task shape (ExamHoerenPaper layout: notes task
 * and multiple-choice task), not the bundled exam content. PNGs land in app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExamRunnerShotTest : BeatShotTestBase() {

    private val passage = E.ExamHoerenPassage(
        id = "render_p1",
        titleDe = "Wie Vulkane überwacht werden",
        audioFile = "pas/none.mp3",
        durationSec = 214.0,
        attributionDe = "Spoken Wikipedia, CC BY-SA",
        audioCheckDe = "Audio per Spracherkennung geprüft.",
        transcriptDe = "Platzhalter."
    )

    private val notes = E.ExamTask.ListeningNotes(
        id = "render_notes",
        passage = passage,
        items = (1..4).map { E.ExamHoerenNote(it, "Notieren Sie das Stichwort Nummer $it.", "Lösung") },
        instructionText = "Sie hören einen Beitrag. Ergänzen Sie die Notizen mit je einem Wort oder einer Zahl.",
        authorshipDe = "Aufgabe von Instinct, nicht von einer Prüfungsstelle."
    )

    private val mc = E.ExamTask.ListeningMc(
        id = "render_mc",
        passages = listOf(passage),
        items = (1..3).map {
            E.ExamHoerenMcItem(
                "render_mc_$it", "Was sagt die Sprecherin zu Punkt $it?",
                listOf("Sie hält ihn für unwichtig.", "Sie bewertet ihn als riskant.", "Sie sieht ihn als gelöst."), 1, "render_p1"
            )
        },
        instructionText = "Sie hören mehrere Aufnahmen. Wählen Sie die richtige Antwort.",
        authorshipDe = "Aufgabe von Instinct, nicht von einer Prüfungsstelle."
    )

    private val reading = E.ExamTask.ReadingProbes(
        id = "render_read",
        passageTitleDe = "Verstehen und Produzieren diagnostizieren",
        passageTextDe = "In der Sprachberatung eines Gesundheitszentrums sitzen jeden Dienstag Menschen, die vor Kurzem " +
            "nach Deutschland gekommen sind und ihre Arztbriefe verstehen wollen. Die Beraterinnen erklären dann nicht nur " +
            "einzelne Wörter, sondern ordnen auch ein, welche Angaben für die Behandlung wichtig sind und welche nicht. " +
            "Mehrere Studien zeigen, dass das reine Übersetzen häufig nicht ausreicht: Wer nur den Wortlaut kennt, " +
            "übersieht oft, wie dringend eine Empfehlung gemeint ist.",
        items = (1..2).map {
            E.ExamReadingItem("render_r$it", "Welche Aussage passt zum Text (Aufgabe $it)?",
                listOf("Übersetzen genügt immer.", "Einordnung ist oft nötig.", "Beratung ist selten gefragt."), 1, "B")
        }
    )

    private fun render(task: E.ExamTask, kind: E.SectionKind, name: String) {
        val section = E.ExamSectionPlan(kind, listOf(task))
        val paper = E.ExamPaper("render_paper", listOf(section), 0L)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExamSectionRunner(
                        paper = paper, sectionIndex = 0, section = section, secondsLeftInExam = 3 * 3600,
                        readingChoices = mapOf("render_mc_1" to 1), onReadingChoice = { _, _ -> },
                        gapAnswers = mapOf("1" to "Magma"), onGapAnswer = { _, _ -> },
                        essayDrafts = emptyMap(), onEssayChange = { _, _ -> },
                        writingFeedback = emptyMap(), onRequestWritingFeedback = null,
                        onFeedbackReceived = { _, _ -> },
                        spokenTranscripts = emptyMap(), onSpokenTranscript = { _, _ -> },
                        onNextSection = {}, onHandInEarly = {}, onAbort = {}
                    )
                }
            }
        }
        shot(name)
    }

    @Test fun hoerenNotes() = render(notes, E.SectionKind.HOEREN, "exam_runner_hoeren_notes")
    @Test fun hoerenMc() = render(mc, E.SectionKind.HOEREN, "exam_runner_hoeren_mc")
    @Test fun lesen() = render(reading, E.SectionKind.LESEN, "exam_runner_lesen")
}
