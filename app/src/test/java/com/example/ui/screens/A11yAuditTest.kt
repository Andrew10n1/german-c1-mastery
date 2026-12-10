package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.EditorialSectionHeader
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.HubSceneKind
import com.example.ui.ds.ImmersiveHubHeader
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Accessibility regression gates (10 Dec 2026, slice a11y):
 *  1. screen and section title primitives are TalkBack headings,
 *  2. correct/wrong answer states carry a mark and a spoken state, never colour alone,
 *  3. the app destinations do not clip or overflow text at font scale 2.0.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class A11yAuditTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun titlePrimitivesAreHeadings() {
        compose.setContent {
            GermanC1Theme {
                Column {
                    DsScreenHeader(kicker = "K", title = "Bildschirmtitel")
                    DsSectionHeader(title = "Abschnitt")
                    EditorialSectionHeader(kicker = "K", title = "Editorial")
                    ImmersiveHubHeader("K", "Hub", HubSceneKind.Coach, SkillAccent.Hoeren, {}, "hub_back", showScene = false)
                }
            }
        }
        compose.onAllNodes(isHeading).assertCountEquals(4)
    }

    @Test
    fun answerTilesAnnounceRightAndWrongNotJustColour() {
        compose.setContent {
            GermanC1Theme {
                Column {
                    GlassTile("a", "richtig", GlassState.Right, SkillAccent.Hoeren, {}, "tile_right")
                    GlassTile("b", "falsch", GlassState.Wrong, SkillAccent.Hoeren, {}, "tile_wrong")
                }
            }
        }
        compose.onNode(hasContentDescription("Richtig"), useUnmergedTree = true).assertExists()
        compose.onNode(hasContentDescription("Falsch"), useUnmergedTree = true).assertExists()
    }

    @Test
    fun registerQuizMarksCorrectAndPickedWrongOption() {
        compose.setContent { GermanC1Theme { RegisterLeiterScreen(onBack = {}) } }
        compose.onNodeWithTag("register-start-quiz").performScrollTo().performClick()
        compose.onNodeWithTag("register-option-hinschmeißen").performScrollTo().performClick()
        compose.onNodeWithTag("register-mark-hinschmeißen", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("register-mark-das Arbeitsverhältnis beenden", useUnmergedTree = true).assertExists()
        compose.onNode(hasContentDescription("Nicht richtig"), useUnmergedTree = true).assertExists()
        compose.onNode(hasContentDescription("Richtig"), useUnmergedTree = true).assertExists()
    }

    @Test
    fun destinationsDoNotClipTextAtFontScaleTwo() {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val report = StringBuilder()
        var viewModel: com.example.ui.MainViewModel? = null
        try {
            viewModel = A11yAudit.bootToHeute(compose, db, fontScale = 2.0f)
            val violations = mutableListOf<String>()
            violations += A11yAudit.clippedTextViolations(compose, "Heute@2.0")
            for ((tag, name) in listOf("nav_explore" to "Entdecken", "nav_studio" to "Studio", "nav_library" to "Bibliothek")) {
                compose.onNodeWithTag(tag).performClick()
                compose.waitForIdle()
                violations += A11yAudit.clippedTextViolations(compose, "$name@2.0")
            }
            violations.forEach { report.appendLine(it) }
            if (violations.isEmpty()) report.appendLine("no clipped text at font scale 2.0")
            assertTrue("Text clipped at font scale 2.0:\n" + violations.joinToString("\n"), violations.isEmpty())
        } finally {
            File("build/reports/font-scale-audit.txt").apply { parentFile?.mkdirs(); writeText(report.toString()) }
            viewModel?.let { com.example.ui.shutdownMainViewModelForTest(it) }
            db.close()
        }
    }
}
