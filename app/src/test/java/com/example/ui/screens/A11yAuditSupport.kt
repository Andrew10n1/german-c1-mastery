package com.example.ui.screens

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.example.GermanC1AppRoot
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import com.example.ui.theme.GermanC1Theme

/** Shared harness for the accessibility audits: boot the app to Heute, then measure the screen in front. */
internal typealias A11yRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

internal object A11yAudit {

    /** Mounts the real app root (optionally at a system font scale) and clicks through welcome and personalisation. */
    fun bootToHeute(compose: A11yRule, db: AppDatabase, fontScale: Float = 1f): MainViewModel {
        val context = compose.activity.applicationContext
        val vm = MainViewModel(context as Application, db)
        compose.setContent {
            GermanC1Theme {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    GermanC1AppRoot(viewModel = vm)
                }
            }
        }
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithTag("sonare_welcome_start").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("sonare_welcome_start").performClick()
        compose.waitUntil(timeoutMillis = 60_000) {
            compose.onAllNodesWithTag("flow_skip").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("flow_skip").performClick()
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty()
        }
        return vm
    }

    private fun settle(compose: A11yRule) {
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
    }

    /** WCAG 2.5.8: every placed clickable offers [minDp] in at least one unclipped axis pair and a spoken name. */
    fun touchViolations(compose: A11yRule, screen: String, minDp: Float, inlineLinks: Set<String>): List<String> {
        settle(compose)
        val density = compose.density.density
        val minPx = minDp * density - 0.5f
        val out = mutableListOf<String>()
        for (node in compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
            val config = node.config
            val tag = config.getOrNull(SemanticsProperties.TestTag)
            val label = (
                config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
                    ?: config.getOrNull(SemanticsProperties.Text)?.joinToString(" ")
                ).orEmpty().trim()
            val bounds = node.touchBoundsInRoot
            val drawn = node.boundsInRoot
            if (!node.layoutInfo.isPlaced || drawn.width <= 0f || drawn.height <= 0f) continue
            val where = "$screen tag=${tag ?: "-"} label=\"$label\""
            if (label.isEmpty()) out += "UNNAMED $where"
            val w = node.size.width.toFloat()
            val h = node.size.height.toFloat()
            val small = (bounds.width < minPx && w < minPx) || (bounds.height < minPx && h < minPx)
            if (small && label !in inlineLinks) {
                out += "SMALL touch=${"%.1f".format(bounds.width / density)}x${"%.1f".format(bounds.height / density)} $where"
            }
        }
        return out
    }

    /** Text hard-cut (Clip) by its box at the current font scale. Ellipsis is a deliberate choice; didOverflowWidth is unreliable under Robolectric. */
    fun clippedTextViolations(compose: A11yRule, screen: String): List<String> {
        settle(compose)
        val out = mutableListOf<String>()
        for (node in compose.onAllNodes(hasAnyTextLayout).fetchSemanticsNodes()) {
            if (!node.layoutInfo.isPlaced) continue
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val r = results.firstOrNull() ?: continue
            val text = r.layoutInput.text.text.take(40)
            val clipped = r.didOverflowHeight && r.layoutInput.overflow == TextOverflow.Clip
            if (clipped) {
                out += "CLIPPED $screen \"$text\" overflowW=${r.didOverflowWidth} overflowH=${r.didOverflowHeight}"
            }
        }
        return out
    }

    private val hasAnyTextLayout = androidx.compose.ui.test.SemanticsMatcher("has text layout") {
        it.config.contains(SemanticsActions.GetTextLayoutResult)
    }
}
