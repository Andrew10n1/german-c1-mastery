package com.example.ui.icons.glyphs

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object EqGlyphs {
    val learn: ImageVector by lazy {
        glyph("eq_learn") {
            strokePath { moveTo(13f, 2.5f); curveTo(13f, 6f, 9f, 8.5f, 9f, 11f); curveTo(9f, 13f, 10.5f, 14f, 12f, 14f); lineTo(10.5f, 21.5f); curveTo(15f, 17f, 17f, 13.5f, 15f, 11f); curveTo(14f, 9.5f, 12.5f, 9f, 12f, 7f); curveTo(11.5f, 5.5f, 12.5f, 4f, 13f, 2.5f); close() }
        }
    }

    val explore: ImageVector by lazy {
        glyph("eq_explore") {
            circle(12f, 12f, 8f)
            strokePath { moveTo(4f, 12f); curveTo(7f, 7f, 17f, 7f, 20f, 12f); curveTo(17f, 17f, 7f, 17f, 4f, 12f); close() }
            strokePath { moveTo(12f, 4f); curveTo(8f, 7f, 8f, 17f, 12f, 20f); curveTo(16f, 17f, 16f, 7f, 12f, 4f); close() }
            fillCircle(17.5f, 8f, 1f)
        }
    }

    val speak: ImageVector by lazy {
        glyph("eq_speak") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(8f, 10f); curveTo(9.5f, 8f, 11f, 8f, 12f, 10f); curveTo(13f, 12f, 14.5f, 12f, 16f, 10f) }
            strokePath { moveTo(8f, 14f); curveTo(9.5f, 12f, 11f, 12f, 12f, 14f); curveTo(13f, 16f, 14.5f, 16f, 16f, 14f) }
        }
    }

    val progress: ImageVector by lazy {
        glyph("eq_progress") {
            strokePath { moveTo(4f, 17f); curveTo(3f, 11f, 6f, 6f, 12f, 6f); curveTo(18f, 6f, 21f, 11f, 20f, 17f) }
            strokePath { moveTo(12f, 15f); lineTo(16f, 11f) }
            fillCircle(12f, 15f, 1f)
            fillCircle(20f, 17f, 1.5f)
        }
    }

    val profile: ImageVector by lazy {
        glyph("eq_profile") {
            circle(12f, 8f, 3.5f)
            strokePath { moveTo(4f, 20f); curveTo(4.5f, 16.5f, 7f, 14.5f, 12f, 14.5f); curveTo(17f, 14.5f, 19.5f, 16.5f, 20f, 20f) }
        }
    }

    val conversation: ImageVector by lazy {
        glyph("eq_conversation") {
            strokePath { moveTo(3f, 6f); curveTo(3f, 4.5f, 4f, 4f, 5.5f, 4f); lineTo(13f, 4f); curveTo(14.5f, 4f, 15f, 5f, 15f, 6.5f); lineTo(15f, 10f); curveTo(15f, 11.5f, 14f, 12f, 12.5f, 12f); lineTo(8f, 12f); lineTo(4f, 15f); lineTo(4.5f, 12f); curveTo(3.5f, 11.5f, 3f, 10.5f, 3f, 9f); close() }
            strokePath { moveTo(10f, 13f); curveTo(10f, 12f, 11f, 11f, 12f, 11f); lineTo(18f, 11f); curveTo(20f, 11f, 21f, 12f, 21f, 14f); lineTo(21f, 16f); curveTo(21f, 17f, 20f, 18f, 19f, 18f); lineTo(20f, 21f); lineTo(16f, 18f); lineTo(13f, 18f); curveTo(11f, 18f, 10f, 17f, 10f, 15f); close() }
            strokePath { moveTo(6f, 8f); curveTo(8f, 7f, 10f, 7f, 12f, 8f); moveTo(14f, 14.5f); curveTo(15f, 14f, 17f, 14f, 18f, 14.5f) }
        }
    }

    val grammar: ImageVector by lazy {
        glyph("eq_grammar") {
            strokePath { moveTo(5f, 5f); curveTo(5f, 3.5f, 6f, 3f, 7.5f, 3f); curveTo(9f, 3f, 9.5f, 4f, 9.5f, 5.5f); lineTo(9.5f, 7f); curveTo(9.5f, 8f, 10.5f, 9f, 12f, 9f); curveTo(13.5f, 9f, 14.5f, 10f, 14.5f, 11.5f); lineTo(14.5f, 13f); curveTo(14.5f, 14.5f, 15.5f, 15f, 17f, 15f); curveTo(18.5f, 15f, 19f, 16f, 19f, 17.5f); curveTo(19f, 19f, 18f, 20f, 16.5f, 20f); curveTo(15f, 20f, 14.5f, 19f, 14.5f, 17.5f); lineTo(14.5f, 16f); curveTo(14.5f, 15f, 13.5f, 14f, 12f, 14f); curveTo(10.5f, 14f, 9.5f, 13f, 9.5f, 11.5f); lineTo(9.5f, 10f); curveTo(9.5f, 9f, 8.5f, 8f, 7f, 8f); curveTo(5.5f, 8f, 5f, 7f, 5f, 5.5f); close() }
            fillCircle(7f, 5.5f, 1f)
            fillCircle(17f, 17.5f, 1f)
        }
    }

    val vocabulary: ImageVector by lazy {
        glyph("eq_vocabulary") {
            strokePath { moveTo(5f, 5f); curveTo(5f, 4f, 6f, 3.5f, 7f, 3.5f); lineTo(17f, 3.5f); curveTo(18f, 3.5f, 19f, 4f, 19f, 5f); lineTo(19f, 9f); curveTo(19f, 10f, 18f, 10.5f, 17f, 10.5f); lineTo(7f, 10.5f); curveTo(6f, 10.5f, 5f, 10f, 5f, 9f); close() }
            strokePath { moveTo(5f, 14f); curveTo(5f, 13f, 6f, 12.5f, 7f, 12.5f); lineTo(17f, 12.5f); curveTo(18f, 12.5f, 19f, 13f, 19f, 14f); lineTo(19f, 18f); curveTo(19f, 19f, 18f, 19.5f, 17f, 19.5f); lineTo(7f, 19.5f); curveTo(6f, 19.5f, 5f, 19f, 5f, 18f); close() }
        }
    }

    val listening: ImageVector by lazy {
        glyph("eq_listening") {
            strokePath { moveTo(4f, 9f); lineTo(7f, 9f); lineTo(10f, 6f); curveTo(10.5f, 5.5f, 11.5f, 6f, 11.5f, 7f); lineTo(11.5f, 17f); curveTo(11.5f, 18f, 10.5f, 18.5f, 10f, 18f); lineTo(7f, 15f); lineTo(4f, 15f); close() }
            strokePath { moveTo(14f, 8f); curveTo(18f, 10f, 18f, 14f, 14f, 16f); moveTo(16f, 5f); curveTo(22f, 8f, 22f, 16f, 16f, 19f) }
        }
    }

    val reading: ImageVector by lazy {
        glyph("eq_reading") {
            strokePath { moveTo(12f, 6f); curveTo(9f, 4f, 6f, 4f, 3.5f, 5f); curveTo(3f, 5f, 3f, 5.5f, 3f, 6f); lineTo(3f, 18f); curveTo(6f, 17f, 9f, 17f, 12f, 19f); curveTo(15f, 17f, 18f, 17f, 21f, 18f); lineTo(21f, 6f); curveTo(21f, 5.5f, 21f, 5f, 20.5f, 5f); curveTo(18f, 4f, 15f, 4f, 12f, 6f); close() }
            strokePath { moveTo(12f, 6f); lineTo(12f, 19f) }
        }
    }

    val writing: ImageVector by lazy {
        glyph("eq_writing") {
            strokePath { moveTo(4f, 18f); curveTo(7f, 15f, 8f, 10f, 12f, 10f); curveTo(16f, 10f, 17f, 6f, 20f, 4f) }
            strokePath { moveTo(16f, 4f); curveTo(18f, 5f, 19f, 6f, 20f, 8f) }
            fillCircle(4f, 18f, 1f)
            fillCircle(20f, 4f, 1f)
        }
    }

    val mission: ImageVector by lazy {
        glyph("eq_mission") {
            circle(12f, 12f, 8f)
            circle(12f, 12f, 4f)
            strokePath { moveTo(12f, 2f); curveTo(10f, 2f, 9f, 3.5f, 9f, 5f); lineTo(15f, 5f); curveTo(15f, 3.5f, 14f, 2f, 12f, 2f); close() }
            fillCircle(12f, 12f, 1f)
        }
    }

    val streak: ImageVector by lazy {
        glyph("eq_streak") {
            fillCircle(7f, 16f, 2f)
            fillCircle(12f, 12f, 2f)
            fillCircle(17f, 8f, 2f)
            strokePath { moveTo(5f, 19f); curveTo(9f, 18f, 12f, 15f, 19f, 5f) }
        }
    }

    val settings: ImageVector by lazy {
        glyph("eq_settings") {
            circle(12f, 12f, 7.5f)
            circle(12f, 12f, 2f)
            fillCircle(12f, 4.5f, 0.75f)
            fillCircle(18.5f, 8.25f, 0.75f)
            fillCircle(18.5f, 15.75f, 0.75f)
            fillCircle(12f, 19.5f, 0.75f)
            fillCircle(5.5f, 15.75f, 0.75f)
            fillCircle(5.5f, 8.25f, 0.75f)
        }
    }

    // New icons for Daily Plan Navigator
    val quiz: ImageVector by lazy {
        glyph("eq_quiz") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 9f); moveTo(8f, 9f); lineTo(12f, 13f); lineTo(16f, 9f) }
            strokePath { moveTo(12f, 9f); lineTo(12f, 21f) }
            fillCircle(12f, 21f, 2f)
        }
    }

    val write: ImageVector by lazy {
        glyph("eq_write") {
            strokePath { moveTo(4f, 19f); lineTo(4f, 5f); curveTo(4f, 3f, 6f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(20f, 19f); lineTo(20f, 5f); curveTo(20f, 3f, 18f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(8f, 11f); lineTo(16f, 11f); moveTo(8f, 14f); lineTo(14f, 14f) }
        }
    }

    val listen: ImageVector by lazy {
        glyph("eq_listen") {
            strokePath { moveTo(4f, 9f); lineTo(7f, 9f); lineTo(10f, 6f); curveTo(10.5f, 5.5f, 11.5f, 6f, 11.5f, 7f); lineTo(11.5f, 17f); curveTo(11.5f, 18f, 10.5f, 18.5f, 10f, 18f); lineTo(7f, 15f); lineTo(4f, 15f); close() }
            strokePath { moveTo(14f, 8f); curveTo(18f, 10f, 18f, 14f, 14f, 16f); moveTo(16f, 5f); curveTo(22f, 8f, 22f, 16f, 16f, 19f) }
        }
    }

    val srs: ImageVector by lazy {
        glyph("eq_srs") {
            strokePath { moveTo(12f, 4f); curveTo(8f, 4f, 5f, 7f, 5f, 12f); curveTo(5f, 17f, 8f, 20f, 12f, 20f); curveTo(16f, 20f, 19f, 17f, 19f, 12f); curveTo(19f, 7f, 16f, 4f, 12f, 4f); close() }
            strokePath { moveTo(12f, 12f); lineTo(12f, 7f); lineTo(16f, 10f) }
            strokePath { moveTo(12f, 12f); lineTo(16f, 12f); moveTo(8f, 12f); lineTo(8f, 16f) }
        }
    }

    val repo: ImageVector by lazy {
        glyph("eq_repo") {
            strokePath { moveTo(6f, 4f); lineTo(18f, 4f); lineTo(22f, 8f); lineTo(22f, 16f); lineTo(18f, 20f); lineTo(6f, 20f); lineTo(2f, 16f); lineTo(2f, 8f); close() }
            strokePath { moveTo(6f, 8f); lineTo(6f, 16f); moveTo(10f, 8f); lineTo(10f, 16f); moveTo(14f, 8f); lineTo(14f, 16f) }
        }
    }

    val tactical: ImageVector by lazy {
        glyph("eq_tactical") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 15f); moveTo(4f, 15f); lineTo(20f, 15f) }
            strokePath { moveTo(4f, 9f); lineTo(20f, 9f); moveTo(6f, 9f); lineTo(6f, 3f); moveTo(18f, 9f); lineTo(18f, 3f) }
            fillCircle(12f, 18f, 3f)
        }
    }

    val transfer: ImageVector by lazy {
        glyph("eq_transfer") {
            strokePath { moveTo(4f, 12f); lineTo(20f, 12f) }
            strokePath { moveTo(14f, 6f); lineTo(20f, 12f); lineTo(14f, 18f) }
            strokePath { moveTo(10f, 12f); lineTo(10f, 6f); moveTo(10f, 12f); lineTo(10f, 18f) }
        }
    }

    val pin: ImageVector by lazy {
        glyph("eq_pin") {
            strokePath { moveTo(12f, 3f); curveTo(12f, 1f, 14f, 1f, 14f, 3f); lineTo(14f, 14f); curveTo(14f, 16f, 12f, 18f, 12f, 18f); curveTo(12f, 18f, 10f, 16f, 10f, 14f); lineTo(10f, 3f); curveTo(10f, 1f, 12f, 1f, 12f, 3f); close() }
            fillCircle(12f, 10f, 2f)
        }
    }

    val swap_vertical: ImageVector by lazy {
        glyph("eq_swap_vertical") {
            strokePath { moveTo(7f, 14f); lineTo(12f, 19f); lineTo(17f, 14f) }
            strokePath { moveTo(7f, 10f); lineTo(12f, 5f); lineTo(17f, 10f) }
            strokePath { moveTo(7f, 14f); lineTo(17f, 14f); moveTo(7f, 10f); lineTo(17f, 10f) }
        }
    }

    val chevron_up: ImageVector by lazy {
        glyph("eq_chevron_up") {
            strokePath { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
        }
    }

    val chevron_down: ImageVector by lazy {
        glyph("eq_chevron_down") {
            strokePath { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }

    val chevron_left: ImageVector by lazy {
        glyph("eq_chevron_left") {
            strokePath { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
        }
    }

    val adaptation: ImageVector by lazy {
        glyph("eq_adaptation") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(12f, 3f); lineTo(12f, 7f); moveTo(12f, 17f); lineTo(12f, 21f) }
            strokePath { moveTo(3f, 12f); lineTo(7f, 12f); moveTo(17f, 12f); lineTo(21f, 12f) }
            strokePath { moveTo(6f, 6f); lineTo(10f, 10f); moveTo(14f, 10f); lineTo(18f, 6f) }
            strokePath { moveTo(6f, 18f); lineTo(10f, 14f); moveTo(14f, 14f); lineTo(18f, 18f) }
        }
    }

    val timer: ImageVector by lazy {
        glyph("eq_timer") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(12f, 12f); lineTo(12f, 6f); lineTo(17f, 10f) }
            strokePath { moveTo(12f, 12f); lineTo(16f, 15f) }
        }
    }

    val search: ImageVector by lazy {
        glyph("eq_search") {
            circle(10f, 10f, 6f)
            strokePath { moveTo(16f, 16f); lineTo(21f, 21f) }
        }
    }

    val play: ImageVector by lazy {
        glyph("eq_play") {
            strokePath { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
        }
    }

    val pause: ImageVector by lazy {
        glyph("eq_pause") {
            strokePath { moveTo(9f, 5f); lineTo(9f, 19f); moveTo(15f, 5f); lineTo(15f, 19f) }
        }
    }

    val fullscreen: ImageVector by lazy {
        glyph("eq_fullscreen") {
            strokePath { moveTo(4f, 9f); lineTo(4f, 4f); lineTo(9f, 4f); moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f); moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f); moveTo(9f, 20f); lineTo(4f, 20f); lineTo(4f, 15f) }
        }
    }

    val fullscreenExit: ImageVector by lazy {
        glyph("eq_fullscreen_exit") {
            strokePath { moveTo(9f, 4f); lineTo(9f, 9f); lineTo(4f, 9f); moveTo(15f, 4f); lineTo(15f, 9f); lineTo(20f, 9f); moveTo(20f, 15f); lineTo(15f, 15f); lineTo(15f, 20f); moveTo(9f, 20f); lineTo(9f, 15f); lineTo(4f, 15f) }
        }
    }

    val commander: ImageVector by lazy {
        glyph("eq_commander") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 9f) }
            strokePath { moveTo(4f, 9f); lineTo(20f, 9f) }
            strokePath { moveTo(4f, 9f); lineTo(6f, 13f); lineTo(10f, 9f); moveTo(14f, 9f); lineTo(18f, 13f); lineTo(20f, 9f) }
            strokePath { moveTo(7f, 18f); lineTo(17f, 18f); moveTo(10f, 15f); lineTo(10f, 21f); moveTo(14f, 15f); lineTo(14f, 21f) }
        }
    }

    // Four destination glyphs share a 24-unit field, the same stroke, and a filled active detail.
    val dockToday by lazy { dockToday(false) }
    val dockTodaySelected by lazy { dockToday(true) }
    private fun dockToday(active: Boolean) = glyph("eq_dock_today_$active") {
        strokePath { moveTo(4f, 12f); lineTo(7f, 12f); lineTo(9f, 7f); lineTo(12f, 17f); lineTo(15f, 9f); lineTo(17f, 12f); lineTo(20f, 12f) }
        if (active) fillCircle(20f, 12f, 1.8f)
    }

    val dockExplore by lazy { dockExplore(false) }
    val dockExploreSelected by lazy { dockExplore(true) }
    private fun dockExplore(active: Boolean) = glyph("eq_dock_explore_$active") {
        circle(12f, 12f, 8f)
        strokePath { moveTo(15f, 9f); lineTo(13.5f, 13.5f); lineTo(9f, 15f); lineTo(10.5f, 10.5f); close() }
        if (active) fillCircle(12f, 12f, 1.8f)
    }

    val dockStudio by lazy { dockStudio(false) }
    val dockStudioSelected by lazy { dockStudio(true) }
    private fun dockStudio(active: Boolean) = glyph("eq_dock_studio_$active") {
        strokePath { moveTo(5f, 10f); lineTo(5f, 14f); moveTo(8.5f, 7.5f); lineTo(8.5f, 16.5f); moveTo(12f, 4f); lineTo(12f, 20f); moveTo(15.5f, 7.5f); lineTo(15.5f, 16.5f); moveTo(19f, 10f); lineTo(19f, 14f) }
        if (active) fillCircle(12f, 12f, 2.5f)
    }

    val dockLibrary by lazy { dockLibrary(false) }
    val dockLibrarySelected by lazy { dockLibrary(true) }
    private fun dockLibrary(active: Boolean) = glyph("eq_dock_library_$active") {
        strokePath { moveTo(4f, 5f); curveTo(7f, 4f, 10f, 5f, 12f, 7f); curveTo(14f, 5f, 17f, 4f, 20f, 5f); lineTo(20f, 18f); curveTo(17f, 17f, 14f, 18f, 12f, 20f); curveTo(10f, 18f, 7f, 17f, 4f, 18f); close(); moveTo(12f, 7f); lineTo(12f, 20f) }
        if (active) fillCircle(16f, 11f, 1.6f)
    }

    private fun glyph(name: String, draw: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(draw).build()

    private fun ImageVector.Builder.strokePath(block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private fun ImageVector.Builder.circle(cx: Float, cy: Float, radius: Float) {
        strokePath {
            moveTo(cx + radius, cy)
            curveTo(cx + radius, cy + radius * 0.55f, cx + radius * 0.55f, cy + radius, cx, cy + radius)
            curveTo(cx - radius * 0.55f, cy + radius, cx - radius, cy + radius * 0.55f, cx - radius, cy)
            curveTo(cx - radius, cy - radius * 0.55f, cx - radius * 0.55f, cy - radius, cx, cy - radius)
            curveTo(cx + radius * 0.55f, cy - radius, cx + radius, cy - radius * 0.55f, cx + radius, cy)
            close()
        }
    }

    private fun ImageVector.Builder.fillCircle(cx: Float, cy: Float, radius: Float) {
        path(
            fill = SolidColor(Color.Black),
            stroke = null,
            pathBuilder = {
                moveTo(cx + radius, cy)
                curveTo(cx + radius, cy + radius * 0.55f, cx + radius * 0.55f, cy + radius, cx, cy + radius)
                curveTo(cx - radius * 0.55f, cy + radius, cx - radius, cy + radius * 0.55f, cx - radius, cy)
                curveTo(cx - radius, cy - radius * 0.55f, cx - radius * 0.55f, cy - radius, cx, cy - radius)
                curveTo(cx + radius * 0.55f, cy - radius, cx + radius, cy - radius * 0.55f, cx + radius, cy)
                close()
            }
        )
    }
}
