package com.example.ui.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.domain.errorjournal.DrillSourceSentence
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.FehlerDrill
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeCorrection
import com.example.domain.errorjournal.MistakeKind
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.theme.GermanC1Theme
import org.json.JSONArray
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Render evidence (12 Dec 2026): Fehler-Drill steps, the correction card, and the real-source Schreiben tasks. Fixtures are test data. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class WritingCorrectionDrillShotTest : BeatShotTestBase() {
    private val c = MistakeCorrection(
        "Gestern ich habe mit meinem Kollegen über das neue Projekt gesprochen.",
        "Gestern habe ich mit meinem Kollegen über das neue Projekt gesprochen.",
        "Gestern hab ich mit meinem Kollegen über das neue Projekt geredet.",
        "Im Hauptsatz steht das Verb an zweiter Stelle. Steht „gestern“ vorne, kommt das Verb direkt danach, dann das Subjekt.",
        MistakeKind.ERROR, aiMade = true,
    )
    private val records = ErrorJournalEngine.record(
        emptyList(),
        MistakeObservation(MistakeCategory.WORD_ORDER, MistakeSkill.WRITING, "Gestern ich habe", "Gestern habe ich", c.sentence, 1_000L, c),
    )
    private val sources = listOf(DrillSourceSentence("Gestern habe ich das Spiel im Stadion gesehen und war begeistert.", "Tatoeba"))

    @Test fun drillOwnSentence() {
        compose.setContent { GermanC1Theme { FehlerDrillScreen(FehlerDrill.round(records, sources, 2_000L), onBack = {}) } }
        shot("fehler_drill_own_phone")
    }

    @Test fun drillSameMistakeShowsTheCorrection() {
        compose.setContent { GermanC1Theme { FehlerDrillScreen(FehlerDrill.round(records, sources, 2_000L), onBack = {}) } }
        settle()
        compose.onNodeWithTag("fehler_drill_check", useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        shot("fehler_drill_same_mistake_phone")
    }

    @Test fun drillRealSentence() {
        val after = ErrorJournalEngine.markProduced(records, records.single().key, FehlerDrill.next(records.single(), sources)!!.contextId, 2_000L)
        compose.setContent { GermanC1Theme { FehlerDrillScreen(FehlerDrill.round(after, sources, 2_000L + 86_400L), onBack = {}) } }
        shot("fehler_drill_real_phone")
    }

    @Test fun drillEmpty() {
        compose.setContent { GermanC1Theme { FehlerDrillScreen(emptyList(), onBack = {}, onOpenWriting = {}, openCount = 3) } }
        shot("fehler_drill_empty_phone")
    }

    private fun realTasks() = SchreibenTaskLoader.parse(
        JSONArray(File(listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }, SchreibenTaskLoader.REAL_FILE).readText())
    )

    @Test fun schreibenPickerWithNewFormats() {
        compose.setContent { GermanC1Theme { SchreibenAufgabenScreen(onBack = {}, tasks = realTasks(), onOpenDrill = {}) } }
        shot("schreiben_picker_real_phone")
    }

    @Test fun schreibenSummaryBriefing() {
        compose.setContent { GermanC1Theme { SchreibenAufgabenScreen(onBack = {}, tasks = realTasks(), initialStep = 1, initialFormat = "ZUSAMMENFASSUNG") } }
        shot("schreiben_zusammenfassung_briefing_phone")
    }
}
