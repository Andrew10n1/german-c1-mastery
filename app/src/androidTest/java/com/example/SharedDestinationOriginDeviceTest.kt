package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Navigation acceptance for a disposable phone-width emulator, not a TalkBack or OS Back-gesture test. */
@RunWith(AndroidJUnit4::class)
class SharedDestinationOriginDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private data class Path(
        val tab: String,
        val opener: String,
        val destination: String,
        val expandDetails: Boolean = false,
    )

    @Test fun sharedDestinationsKeepOriginThroughBackReselectAndRecreation() {
        // The Heute Coach card is deliberately absent without scored history. Use only a dedicated
        // disposable Android test installation. Never seed an existing learner installation.
        assumeTrue(InstrumentationRegistry.getArguments().getString("disposableNavigationFixture") == "true")
        val dao = AppDatabase.getInstance(InstrumentationRegistry.getInstrumentation().targetContext).diagnosticDao()
        val ids = List(3) { "nav-origin-test-${UUID.randomUUID()}" }
        try {
            runBlocking {
                val now = System.currentTimeMillis()
                ids.forEachIndexed { index, id ->
                    dao.upsertLearningObservation(
                        LearningObservationEntity(
                            observationId = id, sessionId = null, taskType = "VISUAL_CHECKPOINT",
                            itemVersion = "nav-origin-fixture-1", pillarId = null, scorePercent = 55,
                            dimensionsJson = "{}", rawEvidenceJson = "{}", evaluatorVersion = "nav-origin-fixture",
                            confidence = 1f, isValid = true, validityReason = null, promptId = id,
                            recordingUri = null, createdAt = now - index * 1_000L,
                            skillId = C1SkillDomain.PRAGMATICS.id,
                        )
                    )
                }
            }
            enterApp()
            // Recreate after seeding, so the normal Home startup also reads the fixture if the original
            // controller was already initialized when the observations were inserted.
            compose.activityRule.scenario.recreate()
            enterApp()
            listOf(
                Path("nav_session", "heute_action_profil", "profile_back_btn"),
                Path("nav_session", "heute_coach_card", "coach_back", expandDetails = true),
                Path("nav_studio", "studio_tool_profile", "profile_back_btn"),
                Path("nav_studio", "studio_tool_coach", "coach_back"),
            ).forEach { path ->
                open(path)
                assertOrigin(path)
                compose.activityRule.scenario.recreate()
                assertOrigin(path)
                compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                assertRoot(path)

                open(path)
                assertOrigin(path)
                compose.onNodeWithTag(path.tab).performClick()
                assertRoot(path)
            }
        } finally {
            runBlocking { ids.forEach { dao.deleteLearningObservation(it) } }
        }
    }

    private fun enterApp() {
        compose.waitUntil(60_000) {
            if (exists("nav_session")) true else {
                for (label in listOf("Sonare öffnen", "Später")) {
                    val button = hasText(label) and hasClickAction()
                    if (compose.onAllNodes(button).fetchSemanticsNodes().size == 1) {
                        compose.onNode(button).performClick()
                        break
                    }
                }
                false
            }
        }
    }

    private fun open(path: Path) {
        assertTabCanBeTapped(path.tab)
        compose.onNodeWithTag(path.tab).performClick()
        if (path.expandDetails && !exists(path.opener)) pressInScroll("heute_detail_section")
        pressInScroll(path.opener)
        await(path.destination)
    }

    private fun assertOrigin(path: Path) {
        await(path.destination)
        assertTabCanBeTapped(path.tab)
        compose.onNodeWithTag(path.tab).assertIsSelected()
        compose.onNodeWithTag(if (path.tab == "nav_session") "nav_studio" else "nav_session").assertIsNotSelected()
    }

    private fun assertRoot(path: Path) {
        await(if (path.tab == "nav_session") "heute_action_profil" else "studio_header")
        compose.waitUntil(30_000) { !exists(path.destination) }
        compose.onNodeWithTag(path.tab).assertIsSelected()
    }

    private fun assertTabCanBeTapped(tag: String) {
        await(tag)
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun pressInScroll(tag: String) {
        await(tag)
        compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().performClick()
    }

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun await(tag: String) = compose.waitUntil(30_000) { exists(tag) }
}
