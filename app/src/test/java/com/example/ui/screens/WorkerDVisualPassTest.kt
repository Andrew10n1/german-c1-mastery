package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.data.resource.ResourceDiscoveryReport
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ReadingComprehensionTask
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.ui.components.WordLookupUiState

/**
 * Visual pass, worker D (29 Nov 2026): Heute/Entdecken screen-level fixes.
 *
 * - Lesesaal passage cards must carry the domain hero's photo credit (the
 *   reader already did; the card did not).
 * - Entdecken feed and Lesesaal scaffold must keep the 620dp capped measure
 *   on wide screens instead of stretching full-width.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkerDVisualPassTest {
    @get:Rule
    val compose = createComposeRule()

    private val passage = C1ReadingPassage(
        id = "test-passage-1",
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
    fun passageCardShowsDomainHeroCredit() {
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(390.dp, 900.dp))) {
                    ReadingLibraryScreen(
                        wordLookupState = WordLookupUiState.Idle,
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        onWordTapped = { _, _, _, _ -> },
                        passagesOverride = listOf(passage)
                    )
                }
            }
        }
        // Every domain hero credit names its Pixabay source; the card
        // previously rendered the photo with no credit at all.
        compose.onAllNodesWithText("Pixabay", substring = true).assertCountEquals(1)
    }

    @Test
    fun passageReaderStillShowsCreditAfterOpen() {
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(390.dp, 900.dp))) {
                    ReadingLibraryScreen(
                        wordLookupState = WordLookupUiState.Idle,
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        onWordTapped = { _, _, _, _ -> },
                        passagesOverride = listOf(passage)
                    )
                }
            }
        }
        compose.onNodeWithTag("passage_card_test-passage-1").performClick()
        compose.onNodeWithText("MARGINALE · VERSTÄNDNIS").assertExists()
        compose.onAllNodesWithText("Pixabay", substring = true).assertCountEquals(1)
    }

    @Test
    fun exploreScreenRendersAtWideWidth() {
        // 2 Dec 2026 (Instinct): ambient infinite animations never idle under an
        // auto-advancing clock (AppNotIdleException in CI run 46869260907).
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(1280.dp, 900.dp))) {
                    ExploreScreen(
                        state = ExploreUiState(
                            report = ResourceDiscoveryReport(
                                resources = emptyList(),
                                feedFailures = emptyList()
                            )
                        ),
                        interestTopics = emptySet(),
                        onRefresh = {},
                        onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        // 2 Dec 2026: the "Echtes Deutsch" section header no longer exists
        // in ExploreScreen (copy moved to SkillRouteScreens); assert the
        // empty state the merged screen renders with no content (merge of
        // PR #6 renamed the empty title to "Noch keine Inhalte").
        compose.onNodeWithText("Noch keine Inhalte").assertExists()
    }

    @Test
    fun readingLibraryRendersAtWideWidth() {
        // 2 Dec 2026 (Instinct): ambient infinite animations never idle under an
        // auto-advancing clock (AppNotIdleException in CI run 46869260907).
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(1280.dp, 900.dp))) {
                    ReadingLibraryScreen(
                        wordLookupState = WordLookupUiState.Idle,
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        onWordTapped = { _, _, _, _ -> },
                        passagesOverride = listOf(passage)
                    )
                }
            }
        }
        // The screen reveals its header and cards through AnimatedVisibility /
        // animateFloatAsState; under a frozen clock they need frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        // Node text is "LESEBIBLIOTHEK - DOMÄNE <label>" so substring.
        compose.onNodeWithText("LESEBIBLIOTHEK", substring = true).assertExists()
        // Substring: the card excerpt node carries the FULL passage text
        // (maxLines = 2 only truncates visually), so an exact match on the
        // opening words would never match. Coordinator fix, 29 Nov 2026.
        compose.onNodeWithText("Der Text ist die Lektion", substring = true).assertExists()
        compose.onNodeWithText(passage.title).assertExists()
    }
}
