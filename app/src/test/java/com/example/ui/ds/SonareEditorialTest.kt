package com.example.ui.ds

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Semantics and logic of the Sonare editorial primitives (7 Dec 2026): section header, hero cover, hairline
 * card, press modifier, staggered reveal, drop cap. Text lookups use the unmerged tree because clickable
 * merges descendants (CLAUDE.md); the clock is hand-stepped like the other design-system tests.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SonareEditorialTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle(ms: Long = 1000) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    // ---- pure logic -------------------------------------------------------------------------------------

    @Test
    fun revealDelayGrowsPerStepAndStopsAtTheCap() {
        assertEquals(0, sonareRevealDelayMs(0))
        assertEquals(40, sonareRevealDelayMs(1))
        assertEquals(8 * 40, sonareRevealDelayMs(8))
        assertEquals(8 * 40, sonareRevealDelayMs(50))
        assertEquals(0, sonareRevealDelayMs(-3))
    }

    @Test
    fun dropCapFindsTheFirstLetterAndSkipsOpeningQuotes() {
        assertEquals(0, dropCapIndex("Berlin ist laut."))
        assertEquals(1, dropCapIndex("„Guten Morgen“, sagte sie."))
        assertEquals(3, dropCapIndex("– – 1989 fiel die Mauer."))
        assertEquals(-1, dropCapIndex("… – !"))
        assertEquals(-1, dropCapIndex(""))
    }

    @Test
    fun dropCapStylesExactlyOneCharacterAndKeepsTheText() {
        val style = SpanStyle(color = Color.Red)
        val out = sonareDropCapText("„Guten Morgen“", style)
        assertEquals("„Guten Morgen“", out.text)
        assertEquals(1, out.spanStyles.size)
        assertEquals(1, out.spanStyles[0].start)
        assertEquals(2, out.spanStyles[0].end)

        val plain = sonareDropCapText("… !", style)
        assertEquals("… !", plain.text)
        assertTrue(plain.spanStyles.isEmpty())
    }

    // ---- composables ------------------------------------------------------------------------------------

    @Test
    fun sectionHeaderShowsKickerTitleAndActionAndTitleIsAHeading() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                EditorialSectionHeader(
                    kicker = "Heute",
                    title = "Dein Weg",
                    modifier = Modifier.testTag("hdr"),
                    action = { EditorialHeaderAction("Alle ansehen", { clicks++ }, Modifier.testTag("hdr_action"), onClickLabel = "Alle öffnen") }
                )
            }
        }
        settle()
        compose.onNodeWithText("HEUTE", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Dein Weg", useUnmergedTree = true).assert(isHeading)
        compose.onNodeWithTag("hdr_action").assertHasClickAction().performClick()
        assertEquals(1, clicks)
        val label = compose.onNodeWithTag("hdr_action").fetchSemanticsNode().config[SemanticsActions.OnClick].label
        assertEquals("Alle öffnen", label)
    }

    @Test
    fun sectionHeaderWithBlankKickerAndNoRuleStillRendersTheTitle() {
        compose.setContent { GermanC1Theme { EditorialSectionHeader(kicker = "", title = "Nur Titel", showRule = false) } }
        settle()
        compose.onNodeWithText("Nur Titel", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun heroCoverWithoutPhotoShowsKickerTitleMetaAndContent() {
        compose.setContent {
            GermanC1Theme {
                EditorialHeroCover(
                    title = "Die Zukunft des Wohnens",
                    kicker = "Lesetext",
                    meta = "8 Min · C1",
                    modifier = Modifier.testTag("hero")
                ) { Text("Slot") }
            }
        }
        settle()
        compose.onNodeWithText("LESETEXT", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Die Zukunft des Wohnens", useUnmergedTree = true).assert(isHeading)
        compose.onNodeWithText("8 Min · C1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Slot", useUnmergedTree = true).assertExists()
    }

    @Test
    fun heroCoverIsOnePressableTargetOnlyWhenOnClickIsGiven() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                Column {
                    EditorialHeroCover(title = "Statisch", modifier = Modifier.testTag("hero_static"))
                    EditorialHeroCover(
                        title = "Antippbar", modifier = Modifier.testTag("hero_click"),
                        onClick = { clicks++ }, onClickLabel = "Öffnen"
                    )
                }
            }
        }
        settle()
        compose.onNodeWithTag("hero_static").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        compose.onNodeWithTag("hero_click").assertHasClickAction().performClick()
        assertEquals(1, clicks)
        assertEquals("Öffnen", compose.onNodeWithTag("hero_click").fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }

    @Test
    fun cardClicksAndCarriesSelectedSemantics() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                Column {
                    SonareCard(Modifier.testTag("card_plain")) { Text("Inhalt A") }
                    SonareCard(Modifier.testTag("card_sel"), onClick = { clicks++ }, isSelected = true) { Text("Inhalt B") }
                }
            }
        }
        settle()
        compose.onNodeWithText("Inhalt A", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("card_plain").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        compose.onNodeWithTag("card_sel").assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun pressableHasButtonRoleAndRespectsEnabled() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                Column {
                    Box(Modifier.testTag("p_on").sonarePressable({ clicks++ })) { Text("An") }
                    Box(Modifier.testTag("p_off").sonarePressable({ clicks += 100 }, enabled = false)) { Text("Aus") }
                }
            }
        }
        settle()
        compose.onNodeWithTag("p_on")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
        compose.onNodeWithTag("p_off").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test
    fun revealKeepsContentInTheTreeAndFinishesWithinItsBudget() {
        compose.setContent {
            GermanC1Theme {
                Column {
                    Box(Modifier.sonareReveal(0).testTag("rv0")) { Text("Erster") }
                    Box(Modifier.sonareReveal(7).testTag("rv7")) { Text("Siebter") }
                }
            }
        }
        compose.onNodeWithTag("rv0").assertExists()
        // 7 * 40 ms stagger + 240 ms enter; well inside 1 s.
        settle(1000)
        compose.onNodeWithTag("rv7").assertIsDisplayed()
    }

    @Test
    fun revealCanBeSwitchedOffForASubtree() {
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalSonareReveal provides false) {
                    Box(Modifier.sonareReveal(8).testTag("rv_off")) { Text("Sofort da") }
                }
            }
        }
        // No clock advance at all: with the switch off the node is fully visible from the first frame.
        compose.waitForIdle()
        compose.onNodeWithTag("rv_off").assertIsDisplayed()
    }

    @Test
    fun dropCapTextReadsAsOneUnbrokenString() {
        compose.setContent { GermanC1Theme { SonareDropCapText("Berlin ist laut.", Modifier.testTag("dc")) } }
        settle()
        val texts = compose.onNodeWithTag("dc").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("Berlin ist laut.", texts.joinToString("") { it.text })
    }

    @Test
    fun skillDotTakesItsRequestedSize() {
        compose.setContent {
            GermanC1Theme { SkillDot(SkillAccent.Lesen, 10.dp, Modifier.testTag("dot")) }
        }
        settle()
        val node = compose.onNodeWithTag("dot").fetchSemanticsNode()
        val density = compose.activity.resources.displayMetrics.density
        assertEquals((10 * density).toInt(), node.size.width)
        assertEquals((10 * density).toInt(), node.size.height)
    }
}
