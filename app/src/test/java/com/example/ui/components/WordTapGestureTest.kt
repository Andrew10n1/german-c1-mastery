package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * G1 word-tap detector tests (29 Nov 2026, UNRUN — no JDK/SDK in this workspace;
 * run `:app:testDebugUnitTest --tests "com.example.ui.components.WordTapGestureTest"`
 * on desktop/CI after landing).
 *
 * The device test `PodcastTranscriptPlayerDeviceTest` stayed red after the first
 * G1 fix (`b33b785d`): tapping a transcript cue never invoked `onWordTapped`
 * (`tappedWord` null on both devices). Root cause: the custom detector observed
 * the up in the `Initial` pass (ancestors first) and abandoned the tap on a
 * consumed up. The fix observes the up in the `Main` pass (leaf first) and
 * deletes the consumed-up abandonment. These tests pin that contract at the
 * component level, in the exact nesting the transcript uses: a cue [Text]
 * inside a `LazyColumn` inside a vertically scrolling root.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WordTapGestureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val cue = "Rückgrat trägt eine Gemeinschaft, weil es Zusammenarbeit ermöglicht."

    private val tapped = mutableListOf<Pair<String, String>>()

    private fun renderNested() {
        tapped.clear()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.requiredSize(DpSize(390.dp, 900.dp))) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                        ) {
                            item {
                                TappableGermanText(
                                    text = cue,
                                    onWordTapped = { word, sentence ->
                                        tapped.add(word to sentence)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun renderFlat() {
        tapped.clear()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.requiredSize(DpSize(390.dp, 900.dp))) {
                    TappableGermanText(
                        text = cue,
                        onWordTapped = { word, sentence ->
                            tapped.add(word to sentence)
                        }
                    )
                }
            }
        }
    }

    @Test
    fun tapInNestedScrollContainers_invokesOnWordTapped() {
        renderNested()
        compose.onNodeWithText(cue).performTouchInput {
            click(Offset(6f, 6f))
        }
        assertEquals(
            "G1: tap on a transcript cue must invoke onWordTapped",
            listOf("Rückgrat" to cue),
            tapped
        )
    }

    @Test
    fun tapInFlatLayout_invokesOnWordTapped() {
        renderFlat()
        compose.onNodeWithText(cue).performTouchInput {
            click(Offset(6f, 6f))
        }
        assertEquals(
            "Reader tap must keep working after the G1 pass change",
            listOf("Rückgrat" to cue),
            tapped
        )
    }

    @Test
    fun dragPastSlop_doesNotInvokeOnWordTapped() {
        renderNested()
        compose.onNodeWithText(cue).performTouchInput {
            swipeUp()
        }
        assertTrue(
            "G1: a scroll drag must never fire a word tap",
            tapped.isEmpty()
        )
    }
}
