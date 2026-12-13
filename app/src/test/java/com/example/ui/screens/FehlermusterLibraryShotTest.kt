package com.example.ui.screens

import com.example.data.curriculum.GrammarLibraryExample
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarTopicEntry
import com.example.domain.engine.MistakeTrends
import com.example.domain.errorjournal.MistakeCategory
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Preview renders (12 Dec 2026) of Fehlermuster, the grammar library and the check-in panel. Not a gate. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h2400dp-xxhdpi")
class FehlermusterLibraryShotTest : BeatShotTestBase() {

    private fun p(key: String, label: String, src: MistakeTrends.Source, total: Int, open: Int, rec: Int, w: String?, r: String?, cat: MistakeCategory? = null, arch: String? = null) =
        MistakeTrends.Pattern(key, label, src, total, open, 1, rec, w, r, 0, cat, arch)

    @Test
    fun fehlermuster() {
        val rows = listOf(
            FehlermusterRow(
                p("j:WORD_ORDER", "Wortstellung", MistakeTrends.Source.JOURNAL, 14, 4, 3, "weil ich habe keine Zeit", "weil ich keine Zeit habe", cat = MistakeCategory.WORD_ORDER),
                MistakeTrends.Trend("j:WORD_ORDER", listOf(null, 5, 4, 3, null, 2, 1, 1), 2, 3, MistakeTrends.Verdict.SHRINKING),
                GrammarLibraryTopics.byId("verbstellung")
            ),
            FehlermusterRow(
                p("j:CASE_ENDING", "Kasus und Endungen", MistakeTrends.Source.JOURNAL, 9, 3, 2, "mit ein neuen Kollegen", "mit einem neuen Kollegen", cat = MistakeCategory.CASE_ENDING),
                MistakeTrends.Trend("j:CASE_ENDING", listOf(null, 1, 1, 2, 1, 2, 2, 3), 5, 3, MistakeTrends.Verdict.GROWING),
                GrammarLibraryTopics.byId("adjektivendungen")
            ),
            FehlermusterRow(
                p("l:REGISTER_COLLOCATION", "Register & Kollokation", MistakeTrends.Source.LEDGER, 3, 2, 0, "Entscheidung machen", "Entscheidung treffen", arch = "REGISTER_COLLOCATION"),
                MistakeTrends.Trend("l:REGISTER_COLLOCATION", listOf(null, null, null, null, null, null, null, 3), 3, 0, MistakeTrends.Verdict.NOT_ENOUGH_WEEKS),
                GrammarLibraryTopics.byId("verb_praeposition")
            ),
        )
        compose.setContent { GermanC1Theme { FehlermusterScreen(rows, onBack = {}) } }
        compose.waitForIdle()
        shot("fehlermuster_390")
    }

    @Test
    fun library() {
        val entries = GrammarLibraryTopics.all.map {
            GrammarTopicEntry(
                it,
                if (it.id == "verbstellung") listOf(
                    GrammarLibraryExample("Wir blieben drin, weil es draußen stark geregnet hat.", "weil", "Tatoeba"),
                    GrammarLibraryExample("Er rief sofort an, nachdem er die Nachricht gelesen hatte.", "nachdem", "UD German-GSD"),
                ) else emptyList()
            )
        }
        compose.setContent { GermanC1Theme { GrammatikBibliothekScreen(entries, onBack = {}, openTopicId = "verbstellung") } }
        compose.waitForIdle()
        shot("grammatik_bibliothek_390")
    }

    @Test
    fun checkInPanel() {
        compose.setContent {
            GermanC1Theme {
                CheckInProgressContent(
                    12,
                    listOf(
                        "Gesamt: gleich geblieben (B2.2), im Rahmen der Messgenauigkeit.",
                        "Hören: messbar gestiegen (B2.1 → B2.2).",
                        "Grammatik und Wortschatz: B2.2 → C1.1, aber noch im Rahmen der Messgenauigkeit, also kein sicherer Unterschied."
                    )
                )
            }
        }
        compose.waitForIdle()
        shot("checkin_panel_390")
    }
}
