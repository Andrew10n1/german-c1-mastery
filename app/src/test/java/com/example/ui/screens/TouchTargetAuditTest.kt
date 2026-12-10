package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import com.example.GermanC1AppRoot
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Accessibility gate for the five destinations (WCAG 2.2 AA 2.5.8): every interactive
 * node offers at least a 44 dp square to the finger and announces a name.
 *
 * Inline links inside running text are the one accepted exception (WCAG 2.5.8 inline
 * exception); they are listed in [INLINE_TEXT_LINKS] with the reason, never silenced
 * silently.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class TouchTargetAuditTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val minDp = 44f

    @Test
    fun everyDestinationOffersFortyFourDpTargetsWithNames() {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val report = StringBuilder()
        var viewModel: MainViewModel? = null
        try {
            val vm = MainViewModel(context as android.app.Application, db)
            viewModel = vm
            compose.setContent {
                GermanC1Theme() {
                    GermanC1AppRoot(viewModel = vm)
                }
            }
            // 2 Dec 2026 (redesign): a fresh install opens on the skippable
            // SonareWelcomeScreen; click through it to reach Heute, exactly
            // like HomeToSessionNavigationTest does.
            compose.waitUntil(timeoutMillis = 30_000) {
                compose.onAllNodesWithTag("sonare_welcome_start").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("sonare_welcome_start").performClick()
            // 3 Dec 2026 (Instinct, lane I): Dein Deutsch follows the welcome on new installs; "Später" skips.
            compose.waitUntil(timeoutMillis = 60_000) {
                compose.onAllNodesWithTag("flow_skip").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("flow_skip").performClick()
            compose.waitUntil(timeoutMillis = 30_000) {
                compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty()
            }

            val violations = mutableListOf<String>()
            violations += audit("Heute")
            for ((tag, name) in DESTINATIONS) {
                compose.onNodeWithTag(tag).performClick()
                compose.waitForIdle()
                violations += audit(name)
            }

            report.appendLine("audited destinations: Heute, ${DESTINATIONS.joinToString { it.second }}")
            if (violations.isEmpty()) {
                report.appendLine("no undersized or unnamed interactive nodes")
            } else {
                violations.forEach { report.appendLine(it) }
            }
            assertTrue(
                "Touch-target violations:\n" + violations.joinToString("\n"),
                violations.isEmpty()
            )
        } finally {
            File("build/reports/touch-target-audit.txt").apply {
                parentFile?.mkdirs()
                writeText(report.toString())
            }
            // 2 Dec 2026 (Instinct, lane G): stop ViewModel work before closing
            // the database so its crash cannot leak into the next TestScope test.
            viewModel?.let { com.example.ui.shutdownMainViewModelForTest(it) }
            db.close()
        }
    }

    /**
     * 10 Dec 2026 (slice a11y): the same 44 dp + accessible-name gate on every Studio sub-route
     * (tile, audit, back to Studio). Tiles below the fold are scrolled into view first.
     */
    @Test
    fun studioSubRoutesOfferFortyFourDpTargetsWithNames() {
        val db = Room.inMemoryDatabaseBuilder(compose.activity.applicationContext, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val report = StringBuilder()
        var viewModel: MainViewModel? = null
        try {
            viewModel = A11yAudit.bootToHeute(compose, db)
            compose.onNodeWithTag("nav_studio").performClick()
            compose.waitForIdle()
            val violations = mutableListOf<String>()
            for (tag in STUDIO_SUB_ROUTES) {
                compose.onNodeWithTag(tag).performScrollTo().performClick()
                compose.waitForIdle()
                violations += A11yAudit.touchViolations(compose, tag, minDp, INLINE_TEXT_LINKS)
                // Back to the Studio root through the dock (sub-routes resolve to their parent tab).
                if (compose.onAllNodesWithTag("nav_studio").fetchSemanticsNodes().isNotEmpty()) {
                    compose.onNodeWithTag("nav_studio").performClick()
                } else {
                    compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                }
                // Some routes (Fortschritt) keep their own dock tab highlighted; fall back to system Back.
                if (compose.onAllNodesWithTag("studio_header").fetchSemanticsNodes().isEmpty()) {
                    compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
                    compose.waitForIdle()
                }
                try {
                    compose.waitUntil(timeoutMillis = 15_000) {
                        compose.onAllNodesWithTag("studio_header").fetchSemanticsNodes().isNotEmpty()
                    }
                } catch (e: ComposeTimeoutException) {
                    val tags = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("tagged") {
                        it.config.getOrNull(SemanticsProperties.TestTag) != null
                    }).fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
                    throw AssertionError("Did not return to Studio after $tag; visible tags: $tags", e)
                }
            }
            report.appendLine("audited Studio sub-routes: ${STUDIO_SUB_ROUTES.joinToString()}")
            violations.forEach { report.appendLine(it) }
            assertTrue("Studio touch-target violations:\n" + violations.joinToString("\n"), violations.isEmpty())
        } finally {
            File("build/reports/touch-target-audit-studio.txt").apply { parentFile?.mkdirs(); writeText(report.toString()) }
            viewModel?.let { com.example.ui.shutdownMainViewModelForTest(it) }
            db.close()
        }
    }

    private fun audit(screen: String): List<String> {
        // Let enter animations and content-size changes settle so bounds are final.
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        val density = compose.density.density
        val minPx = minDp * density - 0.5f
        val out = mutableListOf<String>()
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        for (node in nodes) {
            val config = node.config
            val tag = config.getOrNull(SemanticsProperties.TestTag)
            val label = (
                config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
                    ?: config.getOrNull(SemanticsProperties.Text)?.joinToString(" ")
                ).orEmpty().trim()
            val bounds = node.touchBoundsInRoot
            val drawn = node.boundsInRoot
            // boundsInRoot and touchBoundsInRoot are clipped to the window, so a
            // card that is half scrolled out of a horizontal strip reports a
            // 19 dp sliver even though its own target is 170 dp wide. The gate
            // measures the node's unclipped layout size for that reason.
            val targetWidth = node.size.width.toFloat()
            val targetHeight = node.size.height.toFloat()
            val where = "$screen tag=${tag ?: "-"} label=\"$label\""

            // Off-screen nodes (below the fold, collapsed sections) report a zero rect and
            // cannot be tapped, so only nodes that are actually drawn are measured. Content
            // inside long scrollers is audited where it first appears; the rest is covered
            // by the per-screen render tests.
            if (!node.layoutInfo.isPlaced || drawn.width <= 0f || drawn.height <= 0f) continue
            if (label.isEmpty()) {
                out += "UNNAMED ${"%.1f".format(bounds.width / density)}x${
                    "%.1f".format(bounds.height / density)
                } at ${"%.0f".format(drawn.left / density)},${"%.0f".format(drawn.top / density)} $where config=$config"
            }
            // Pass when either the (clipped) touch rect or the unclipped layout is
            // large enough: small glyphs such as "COACH ↗" carry a 48 dp minimum
            // touch rect, while wide cards half scrolled out of a strip carry a
            // full 170 dp layout against a clipped sliver.
            val small = (bounds.width < minPx && targetWidth < minPx) ||
                (bounds.height < minPx && targetHeight < minPx)
            if (small && label !in INLINE_TEXT_LINKS) {
                out += "SMALL touch=${"%.1f".format(bounds.width / density)}x${
                    "%.1f".format(bounds.height / density)
                } drawn=${"%.1f".format(drawn.width / density)}x${
                    "%.1f".format(drawn.height / density)
                } $where"
            }
        }
        return out
    }

    private companion object {
        val STUDIO_SUB_ROUTES = listOf(
            "studio_tool_review", "studio_tool_curriculum", "studio_tool_fortschritt",
            "studio_start_listening", "studio_start_speaking", "studio_tool_hoerbuch", "studio_tool_podcasts",
            "studio_tool_nachsprechen", "studio_tool_aussprache", "studio_start_reading",
            "studio_tool_lesetexte", "studio_tool_meine_quellen", "studio_start_writing", "studio_tool_schreiben"
        )

        val DESTINATIONS = listOf(
            "nav_explore" to "Entdecken",
            "nav_studio" to "Studio",
            "nav_library" to "Bibliothek"
        )

        /** WCAG 2.5.8 inline exception: text links that flow inside a paragraph. */
        val INLINE_TEXT_LINKS = setOf(
            "Quellen & Lizenzen",
            "Datenschutz",
            "AGB",
            "Impressum"
        )
    }
}

