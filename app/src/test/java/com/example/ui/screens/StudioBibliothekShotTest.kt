package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.resource.GermanLearningResource
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ReadingComprehensionTask
import com.example.ui.components.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the two new four-destination surfaces (30 Nov 2026):
 * Studio at phone and tablet width, Bibliothek with real saved-word context.
 * Gated behind BEAT_SCREENSHOTS like the other shot suites; PNGs land in
 * app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class StudioBibliothekShotTest : BeatShotTestBase() {

    private fun word(id: String, lemma: String, meaning: String, sentence: String, source: String) =
        SavedWordReviewItem(
            word = SavedWordSenseEntity(
                id = id,
                senseKey = "sense-$id",
                word = lemma,
                lemma = lemma,
                meaningDe = meaning,
                translation = meaning,
                targetLanguage = "de",
                registerDe = "neutral",
                exampleDe = sentence,
                contextSentence = sentence,
                sourceTitle = source,
                sourceUrl = null,
                provenance = "shot",
                createdAt = 0L
            ),
            nextReviewAt = null
        )

    @Test
    fun studioPhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    StudioScreen(
                        dueReviews = 7,
                        savedWords = 24,
                        readingPassageTitle = "Mietpreise in Berlin",
                        readingPassageWordCount = 320,
                        onStartSpeaking = {},
                        onStartListening = {},
                        onStartReading = {},
                        onStartWriting = {},
                        onReviewDue = {},
                        onOpenExam = {},
                        onOpenCurriculum = {}
                    )
                }
            }
        }
        // Updated (3 Dec 2026, Instinct, lane I): Studio's redesign has skill bands with
        // testTags; the old "Szene beginnen" CTA no longer exists. Assert a stable band.
        compose.waitForIdle()
        compose.onNodeWithTag("studio_start_speaking").assertExists()
        shot("studio_phone")
    }

    @Config(sdk = [35], qualifiers = "w800dp-h1280dp-xhdpi")
    @Test
    fun studioTablet() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    StudioScreen(
                        dueReviews = 7,
                        savedWords = 24,
                        readingPassageTitle = "Mietpreise in Berlin",
                        readingPassageWordCount = 320,
                        onStartSpeaking = {},
                        onStartListening = {},
                        onStartReading = {},
                        onStartWriting = {},
                        onReviewDue = {},
                        onOpenExam = {},
                        onOpenCurriculum = {}
                    )
                }
            }
        }
        shot("studio_tablet")
    }

    @Test
    fun bibliothekPhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    BibliothekScreen(
                        savedWords = listOf(
                            word(
                                "w1",
                                "die Miete",
                                "monatliche Zahlung fürs Wohnen",
                                "Die Mieten in Berlin steigen schneller als die Löhne.",
                                "Mietpreise in Berlin"
                            ),
                            word(
                                "w2",
                                "der Mietendeckel",
                                "gesetzliche Obergrenze für Mieten",
                                "Der Mietendeckel wurde vom Gericht gekippt.",
                                "Mietpreise in Berlin"
                            ),
                            word(
                                "w3",
                                "verdrängen",
                                "aus einem Viertel hinausdrücken",
                                "Neue Wohnungen verdrängen die alten Bewohner.",
                                "Stadt im Wandel"
                            )
                        ),
                        savedResources = listOf(
                            GermanLearningResource(
                                id = "res-1",
                                title = "Mietpreise in Berlin",
                                sourceName = "Deutschlandfunk",
                                url = "https://example.org/mieten",
                                format = GermanResourceFormat.PODCAST,
                                summaryDe = "Eine Reportage über Mieten.",
                                publishedAt = null,
                                relatedSkills = emptySet(),
                                accessNoteDe = "Frei zugänglich"
                            ),
                            GermanLearningResource(
                                id = "res-2",
                                title = "Wie Städte wachsen",
                                sourceName = "Spektrum",
                                url = "https://example.org/stadt",
                                format = GermanResourceFormat.ARTICLE,
                                summaryDe = "Ein Essay über Urbanisierung.",
                                publishedAt = null,
                                relatedSkills = emptySet(),
                                accessNoteDe = "Frei zugänglich"
                            )
                        ),
                        dueReviewCount = 3,
                        onOpenWord = { _, _, _, _ -> },
                        onReviewWords = {},
                        onOpenResource = {},
                        onOpenReadingRoom = {},
                        onExploreMore = {}
                    )
                }
            }
        }
        compose.onNodeWithText("die Miete").assertExists()
        shot("bibliothek_phone")
    }

    // Audit P5 (3 Dec 2026, Instinct, lane I): Lesesaal had no CI pixel evidence.
    // Deterministic fixture (passagesOverride), same pattern as WorkerDVisualPassTest.
    private val leseSaalePassage = C1ReadingPassage(
        id = "lesesaal-passage-1",
        domain = "WISSENSCHAFT",
        title = "Studienzusammenfassung: Spracherwerb im Erwachsenenalter",
        textType = "Studienzusammenfassung",
        cefrLevel = "C1",
        wordCount = 320,
        source = "Kuratiert; nicht extern zertifiziert",
        text = "Der Text ist die Lektion. Erwachsene lernen Sprachen anders als Kinder, " +
            "doch die Forschung zeigt, dass intensives Lesen den Wortschatz am stärksten fördert.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask(
                type = "GLOBAL",
                question = "Welche Rolle spielt intensives Lesen laut dem Text?",
                options = listOf("Zentral", "Keine"),
                correctIndex = 0,
                explanation = "Der Text nennt intensives Lesen als stärksten Faktor."
            )
        )
    )

    @Test
    fun leseSaalPhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ReadingLibraryScreen(
                        wordLookupState = WordLookupUiState.Idle,
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        onWordTapped = { _, _, _, _ -> },
                        passagesOverride = listOf(leseSaalePassage)
                    )
                }
            }
        }
        // Clock is hand-stepped (autoAdvance=false): produceState needs real clock steps to
        // publish the Ready state, waitForIdle alone never pumps (3 Dec 2026, Instinct).
        repeat(6) { compose.mainClock.advanceTimeBy(250); compose.waitForIdle() }
        compose.onNodeWithTag("passage_card_lesesaal-passage-1").assertExists()
        shot("lesesaal_phone")
    }
}
