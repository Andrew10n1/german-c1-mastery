package com.example.ui.icons.glyphs

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AmgGlyphs {
    val learn: ImageVector by lazy {
        glyph("amg_learn") {
            strokePath { moveTo(4f, 18f); lineTo(12f, 5f); lineTo(20f, 18f); lineTo(15f, 15f); lineTo(12f, 18f); lineTo(9f, 15f); close() }
            strokePath { moveTo(12f, 5f); lineTo(12f, 19f) }
        }
    }

    val explore: ImageVector by lazy {
        glyph("amg_explore") {
            strokePath { moveTo(12f, 2.5f); lineTo(21.5f, 12f); lineTo(12f, 21.5f); lineTo(2.5f, 12f); close() }
            strokePath { moveTo(12f, 2.5f); lineTo(12f, 21.5f); moveTo(2.5f, 12f); lineTo(21.5f, 12f) }
            strokePath { moveTo(12f, 7f); lineTo(17f, 12f); lineTo(12f, 17f); lineTo(7f, 12f); close() }
        }
    }

    val speak: ImageVector by lazy {
        glyph("amg_speak") {
            strokePath { moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 15f); lineTo(13f, 15f); lineTo(7f, 21f); lineTo(8f, 15f); lineTo(4f, 15f); close() }
            strokePath { moveTo(8f, 8f); lineTo(16f, 8f); moveTo(8f, 11f); lineTo(14f, 11f) }
        }
    }

    val progress: ImageVector by lazy {
        glyph("amg_progress") {
            strokePath { moveTo(4f, 19f); lineTo(8f, 15f); lineTo(12f, 16f); lineTo(16f, 9f); lineTo(20f, 5f) }
            strokePath { moveTo(4f, 21f); lineTo(20f, 21f) }
            strokePath {
                moveTo(6f, 19f); lineTo(6f, 17f)
                moveTo(10f, 19f); lineTo(10f, 14f)
                moveTo(14f, 19f); lineTo(14f, 12f)
                moveTo(18f, 19f); lineTo(18f, 8f)
            }
        }
    }

    val profile: ImageVector by lazy {
        glyph("amg_profile") {
            strokePath { moveTo(12f, 3f); lineTo(17f, 6f); lineTo(18f, 11f); lineTo(15f, 14f); lineTo(9f, 14f); lineTo(6f, 11f); lineTo(7f, 6f); close() }
            strokePath { moveTo(3f, 21f); lineTo(5f, 17f); lineTo(9f, 15f); lineTo(15f, 15f); lineTo(19f, 17f); lineTo(21f, 21f); close() }
        }
    }

    val conversation: ImageVector by lazy {
        glyph("amg_conversation") {
            strokePath { moveTo(3f, 4f); lineTo(15f, 4f); lineTo(15f, 12f); lineTo(10f, 12f); lineTo(6f, 16f); lineTo(6f, 12f); lineTo(3f, 12f); close() }
            strokePath { moveTo(10f, 8f); lineTo(21f, 8f); lineTo(21f, 16f); lineTo(18f, 16f); lineTo(18f, 20f); lineTo(14f, 16f); lineTo(10f, 16f) }
        }
    }

    val grammar: ImageVector by lazy {
        glyph("amg_grammar") {
            strokePath { moveTo(4f, 19f); lineTo(10f, 9f); lineTo(16f, 19f); close() }
            strokePath { moveTo(11f, 19f); lineTo(17f, 9f); lineTo(22f, 19f); close() }
            strokePath { moveTo(7f, 7f); lineTo(12f, 3f); lineTo(17f, 7f); close() }
        }
    }

    val vocabulary: ImageVector by lazy {
        glyph("amg_vocabulary") {
            strokePath { moveTo(12f, 2f); lineTo(20f, 7f); lineTo(20f, 17f); lineTo(12f, 22f); lineTo(4f, 17f); lineTo(4f, 7f); close() }
            strokePath { moveTo(12f, 2f); lineTo(12f, 12f); lineTo(20f, 7f); moveTo(12f, 12f); lineTo(20f, 17f); moveTo(12f, 12f); lineTo(4f, 17f); moveTo(12f, 12f); lineTo(4f, 7f) }
        }
    }

    val listening: ImageVector by lazy {
        glyph("amg_listening") {
            strokePath { moveTo(3f, 9f); lineTo(7f, 9f); lineTo(11f, 5f); lineTo(11f, 19f); lineTo(7f, 15f); lineTo(3f, 15f); close() }
            strokePath { moveTo(14f, 8f); lineTo(17f, 12f); lineTo(14f, 16f); moveTo(18f, 5f); lineTo(22f, 12f); lineTo(18f, 19f) }
        }
    }

    val reading: ImageVector by lazy {
        glyph("amg_reading") {
            strokePath { moveTo(4f, 4f); lineTo(15f, 4f); lineTo(20f, 9f); lineTo(20f, 20f); lineTo(4f, 20f); close() }
            strokePath { moveTo(15f, 4f); lineTo(15f, 9f); lineTo(20f, 9f); moveTo(8f, 13f); lineTo(16f, 13f); moveTo(8f, 16f); lineTo(14f, 16f) }
        }
    }

    val writing: ImageVector by lazy {
        glyph("amg_writing") {
            strokePath { moveTo(12f, 3f); lineTo(20f, 17f); lineTo(12f, 21f); lineTo(4f, 17f); close() }
            strokePath { moveTo(8f, 15f); lineTo(16f, 15f); moveTo(12f, 3f); lineTo(12f, 18f) }
        }
    }

    val mission: ImageVector by lazy {
        glyph("amg_mission") {
            strokePath { moveTo(5f, 21f); lineTo(5f, 3f); lineTo(19f, 5f); lineTo(16f, 9f); lineTo(19f, 13f); lineTo(5f, 11f) }
            strokePath { moveTo(8f, 5f); lineTo(11f, 5.5f); lineTo(11f, 8.5f); lineTo(8f, 8f); close(); moveTo(14f, 6f); lineTo(17f, 6.5f); lineTo(16f, 9f); lineTo(14f, 8.5f); close() }
        }
    }

    val streak: ImageVector by lazy {
        glyph("amg_streak") {
            strokePath { moveTo(12f, 2f); lineTo(14f, 9f); lineTo(21f, 7f); lineTo(16f, 13f); lineTo(21f, 18f); lineTo(13f, 16f); lineTo(10f, 22f); lineTo(9f, 14f); lineTo(3f, 12f); lineTo(10f, 10f); close() }
        }
    }

    val settings: ImageVector by lazy {
        glyph("amg_settings") {
            strokePath { moveTo(12f, 2f); lineTo(20f, 6f); lineTo(20f, 18f); lineTo(12f, 22f); lineTo(4f, 18f); lineTo(4f, 6f); close() }
            strokePath { moveTo(12f, 7f); lineTo(16f, 9f); lineTo(16f, 15f); lineTo(12f, 17f); lineTo(8f, 15f); lineTo(8f, 9f); close() }
        }
    }

    // New icons for Daily Plan Navigator
    val quiz: ImageVector by lazy {
        glyph("amg_quiz") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 9f); moveTo(8f, 9f); lineTo(12f, 13f); lineTo(16f, 9f) }
            strokePath { moveTo(12f, 9f); lineTo(12f, 21f) }
            strokePath { moveTo(10f, 21f); lineTo(14f, 21f); lineTo(14f, 23f); lineTo(10f, 23f); close() }
        }
    }

    val write: ImageVector by lazy {
        glyph("amg_write") {
            strokePath { moveTo(4f, 19f); lineTo(4f, 5f); curveTo(4f, 3f, 6f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(20f, 19f); lineTo(20f, 5f); curveTo(20f, 3f, 18f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(8f, 11f); lineTo(16f, 11f); moveTo(8f, 14f); lineTo(14f, 14f) }
        }
    }

    val listen: ImageVector by lazy {
        glyph("amg_listen") {
            strokePath { moveTo(3f, 9f); lineTo(7f, 9f); lineTo(11f, 5f); lineTo(11f, 19f); lineTo(7f, 15f); lineTo(3f, 15f); close() }
            strokePath { moveTo(14f, 8f); lineTo(17f, 12f); lineTo(14f, 16f); moveTo(18f, 5f); lineTo(22f, 12f); lineTo(18f, 19f) }
        }
    }

    val srs: ImageVector by lazy {
        glyph("amg_srs") {
            strokePath { moveTo(4f, 12f); lineTo(20f, 12f); moveTo(12f, 4f); lineTo(12f, 20f) }
            strokePath { moveTo(8f, 8f); lineTo(16f, 16f); moveTo(8f, 16f); lineTo(16f, 8f) }
            strokePath { moveTo(12f, 4f); lineTo(12f, 2f); moveTo(12f, 20f); lineTo(12f, 22f); moveTo(4f, 12f); lineTo(2f, 12f); moveTo(20f, 12f); lineTo(22f, 12f) }
        }
    }

    val repo: ImageVector by lazy {
        glyph("amg_repo") {
            strokePath { moveTo(6f, 4f); lineTo(18f, 4f); lineTo(22f, 8f); lineTo(22f, 16f); lineTo(18f, 20f); lineTo(6f, 20f); lineTo(2f, 16f); lineTo(2f, 8f); close() }
            strokePath { moveTo(6f, 8f); lineTo(6f, 16f); moveTo(10f, 8f); lineTo(10f, 16f); moveTo(14f, 8f); lineTo(14f, 16f) }
        }
    }

    val tactical: ImageVector by lazy {
        glyph("amg_tactical") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 15f); moveTo(4f, 15f); lineTo(20f, 15f) }
            strokePath { moveTo(4f, 9f); lineTo(20f, 9f); moveTo(6f, 9f); lineTo(6f, 3f); moveTo(18f, 9f); lineTo(18f, 3f) }
            strokePath { moveTo(12f, 18f); lineTo(12f, 21f); moveTo(9f, 18f); lineTo(15f, 18f) }
        }
    }

    val transfer: ImageVector by lazy {
        glyph("amg_transfer") {
            strokePath { moveTo(4f, 12f); lineTo(20f, 12f) }
            strokePath { moveTo(14f, 6f); lineTo(20f, 12f); lineTo(14f, 18f) }
            strokePath { moveTo(10f, 12f); lineTo(10f, 6f); moveTo(10f, 12f); lineTo(10f, 18f) }
        }
    }

    val pin: ImageVector by lazy {
        glyph("amg_pin") {
            strokePath { moveTo(12f, 3f); curveTo(12f, 1f, 14f, 1f, 14f, 3f); lineTo(14f, 14f); curveTo(14f, 16f, 12f, 18f, 12f, 18f); curveTo(12f, 18f, 10f, 16f, 10f, 14f); lineTo(10f, 3f); curveTo(10f, 1f, 12f, 1f, 12f, 3f); close() }
            strokePath { moveTo(10f, 9f); lineTo(14f, 9f); moveTo(12f, 7f); lineTo(12f, 11f) }
        }
    }

    val swap_vertical: ImageVector by lazy {
        glyph("amg_swap_vertical") {
            strokePath { moveTo(7f, 14f); lineTo(12f, 19f); lineTo(17f, 14f) }
            strokePath { moveTo(7f, 10f); lineTo(12f, 5f); lineTo(17f, 10f) }
            strokePath { moveTo(7f, 14f); lineTo(17f, 14f); moveTo(7f, 10f); lineTo(17f, 10f) }
        }
    }

    val chevron_up: ImageVector by lazy {
        glyph("amg_chevron_up") {
            strokePath { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
        }
    }

    val chevron_down: ImageVector by lazy {
        glyph("amg_chevron_down") {
            strokePath { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }

    val chevron_left: ImageVector by lazy {
        glyph("amg_chevron_left") {
            strokePath { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
        }
    }

    val adaptation: ImageVector by lazy {
        glyph("amg_adaptation") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 21f); moveTo(3f, 12f); lineTo(21f, 12f) }
            strokePath { moveTo(7f, 7f); lineTo(17f, 17f); moveTo(7f, 17f); lineTo(17f, 7f) }
            strokePath { moveTo(12f, 16f); lineTo(12f, 19f); moveTo(16f, 16f); lineTo(16f, 19f); moveTo(8f, 16f); lineTo(8f, 19f) }
        }
    }

    val timer: ImageVector by lazy {
        glyph("amg_timer") {
            strokePath { moveTo(12f, 4f); curveTo(8f, 4f, 5f, 7f, 5f, 12f); curveTo(5f, 17f, 8f, 20f, 12f, 20f); curveTo(16f, 20f, 19f, 17f, 19f, 12f); curveTo(19f, 7f, 16f, 4f, 12f, 4f); close() }
            strokePath { moveTo(12f, 12f); lineTo(12f, 7f); lineTo(16f, 10f) }
        }
    }

    val search: ImageVector by lazy {
        glyph("amg_search") {
            strokePath { moveTo(10f, 10f); curveTo(13f, 10f, 16f, 13f, 16f, 16f); curveTo(16f, 19f, 13f, 22f, 10f, 22f); curveTo(7f, 22f, 4f, 19f, 4f, 16f); curveTo(4f, 13f, 7f, 10f, 10f, 10f); close() }
            strokePath { moveTo(16f, 16f); lineTo(21f, 21f) }
        }
    }

    val play: ImageVector by lazy {
        glyph("amg_play") {
            strokePath { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
        }
    }

    val commander: ImageVector by lazy {
        glyph("amg_commander") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 9f) }
            strokePath { moveTo(4f, 9f); lineTo(20f, 9f) }
            strokePath { moveTo(4f, 9f); lineTo(6f, 13f); lineTo(10f, 9f); moveTo(14f, 9f); lineTo(18f, 13f); lineTo(20f, 9f) }
            strokePath { moveTo(7f, 18f); lineTo(17f, 18f); moveTo(10f, 15f); lineTo(10f, 21f); moveTo(14f, 15f); lineTo(14f, 21f) }
        }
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
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
            pathBuilder = block
        )
    }
}
