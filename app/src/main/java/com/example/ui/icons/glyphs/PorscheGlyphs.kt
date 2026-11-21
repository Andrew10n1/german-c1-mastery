package com.example.ui.icons.glyphs

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object PorscheGlyphs {
    val learn: ImageVector by lazy {
        glyph("porsche_learn") {
            circle(12f, 12f, 9f)
            circle(12f, 12f, 1f)
            strokePath { moveTo(12f, 12f); lineTo(16.5f, 7f) }
            strokePath { moveTo(12f, 3f); lineTo(12f, 4.5f); moveTo(21f, 12f); lineTo(19.5f, 12f) }
        }
    }

    val explore: ImageVector by lazy {
        glyph("porsche_explore") {
            circle(12f, 12f, 9f)
            circle(12f, 12f, 5f)
            strokePath { moveTo(12f, 3f); lineTo(12f, 7f); moveTo(21f, 12f); lineTo(17f, 12f) }
            strokePath { moveTo(12f, 12f); lineTo(16f, 8f); lineTo(14.5f, 13.5f); close() }
        }
    }

    val speak: ImageVector by lazy {
        glyph("porsche_speak") {
            circle(12f, 12f, 8.5f)
            circle(12f, 12f, 5f)
            strokePath { moveTo(12f, 12f); lineTo(15.5f, 8.5f) }
            strokePath {
                moveTo(12f, 2f); lineTo(12f, 4f)
                moveTo(22f, 12f); lineTo(20f, 12f)
                moveTo(12f, 22f); lineTo(12f, 20f)
                moveTo(2f, 12f); lineTo(4f, 12f)
            }
        }
    }

    val progress: ImageVector by lazy {
        glyph("porsche_progress") {
            strokePath {
                moveTo(4f, 17f)
                curveTo(2f, 10f, 6f, 4f, 12f, 4f)
                curveTo(18f, 4f, 22f, 10f, 20f, 17f)
            }
            strokePath {
                moveTo(5f, 13f); lineTo(7f, 13.5f)
                moveTo(8f, 7f); lineTo(9f, 9f)
                moveTo(16f, 7f); lineTo(15f, 9f)
                moveTo(19f, 13f); lineTo(17f, 13.5f)
                moveTo(12f, 14f); lineTo(16f, 10f)
            }
            circle(12f, 14f, 1f)
        }
    }

    val profile: ImageVector by lazy {
        glyph("porsche_profile") {
            circle(12f, 8f, 3.5f)
            strokePath {
                moveTo(4f, 21f)
                curveTo(4.5f, 16.5f, 7.5f, 14f, 12f, 14f)
                curveTo(16.5f, 14f, 19.5f, 16.5f, 20f, 21f)
            }
        }
    }

    val conversation: ImageVector by lazy {
        glyph("porsche_conversation") {
            circle(9f, 10f, 6f)
            strokePath { moveTo(5f, 15f); lineTo(4f, 18f); lineTo(8f, 16f) }
            strokePath {
                moveTo(15f, 12f)
                curveTo(18.5f, 12f, 21f, 14.5f, 21f, 17f)
                curveTo(21f, 18f, 20.5f, 19f, 20f, 20f)
                moveTo(17f, 12.5f); lineTo(17f, 8f)
            }
            circle(16f, 9f, 5f)
        }
    }

    val grammar: ImageVector by lazy {
        glyph("porsche_grammar") {
            circle(12f, 12f, 4f)
            strokePath {
                moveTo(12f, 2f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 22f)
                moveTo(2f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(22f, 12f)
                moveTo(4.9f, 4.9f); lineTo(7f, 7f)
                moveTo(17f, 17f); lineTo(19.1f, 19.1f)
                moveTo(19.1f, 4.9f); lineTo(17f, 7f)
                moveTo(7f, 17f); lineTo(4.9f, 19.1f)
            }
            circle(12f, 12f, 1.5f)
        }
    }

    val vocabulary: ImageVector by lazy {
        glyph("porsche_vocabulary") {
            circle(12f, 7f, 4f)
            circle(12f, 12f, 6f)
            circle(12f, 17f, 4f)
        }
    }

    val listening: ImageVector by lazy {
        glyph("porsche_listening") {
            strokePath { moveTo(4f, 8f); lineTo(7f, 8f); lineTo(11f, 5f); lineTo(11f, 19f); lineTo(7f, 16f); lineTo(4f, 16f); close() }
            strokePath {
                moveTo(14f, 9f); curveTo(16f, 10f, 16f, 14f, 14f, 15f)
                moveTo(16f, 6f); curveTo(20f, 9f, 20f, 15f, 16f, 18f)
            }
            circle(7.5f, 12f, 1f)
        }
    }

    val reading: ImageVector by lazy {
        glyph("porsche_reading") {
            strokePath {
                moveTo(12f, 6f)
                curveTo(9f, 4f, 6f, 4f, 3f, 5f)
                lineTo(3f, 19f)
                curveTo(6f, 18f, 9f, 18f, 12f, 20f)
                close()
                moveTo(12f, 6f)
                curveTo(15f, 4f, 18f, 4f, 21f, 5f)
                lineTo(21f, 19f)
                curveTo(18f, 18f, 15f, 18f, 12f, 20f)
                close()
                moveTo(12f, 6f); lineTo(12f, 20f)
            }
        }
    }

    val writing: ImageVector by lazy {
        glyph("porsche_writing") {
            strokePath { moveTo(12f, 3f); lineTo(19f, 17f); lineTo(12f, 21f); lineTo(5f, 17f); close() }
            strokePath { moveTo(8f, 15f); lineTo(16f, 15f); moveTo(12f, 3f); lineTo(12f, 18f) }
            circle(12f, 17f, 1f)
        }
    }

    val mission: ImageVector by lazy {
        glyph("porsche_mission") {
            circle(12f, 13f, 8f)
            strokePath { moveTo(12f, 2f); lineTo(12f, 5f); moveTo(9f, 2f); lineTo(15f, 2f) }
            strokePath { moveTo(12f, 13f); lineTo(12f, 8f); moveTo(12f, 13f); lineTo(16f, 15f) }
            circle(12f, 13f, 1f)
        }
    }

    val streak: ImageVector by lazy {
        glyph("porsche_streak") {
            strokePath {
                moveTo(4f, 19f)
                curveTo(6f, 17f, 8f, 14f, 10f, 13f)
                curveTo(12f, 11f, 14f, 12f, 16f, 9f)
                curveTo(18f, 7f, 19f, 6f, 20f, 4f)
            }
            circle(20f, 4f, 1.5f)
            circle(8f, 15f, 1f)
        }
    }

    val settings: ImageVector by lazy {
        glyph("porsche_settings") {
            circle(12f, 12f, 7f)
            circle(12f, 12f, 3f)
            strokePath {
                moveTo(12f, 2f); lineTo(12f, 4f)
                moveTo(12f, 20f); lineTo(12f, 22f)
                moveTo(2f, 12f); lineTo(4f, 12f)
                moveTo(20f, 12f); lineTo(22f, 12f)
                moveTo(5f, 5f); lineTo(6.5f, 6.5f)
                moveTo(17.5f, 17.5f); lineTo(19f, 19f)
                moveTo(19f, 5f); lineTo(17.5f, 6.5f)
                moveTo(6.5f, 17.5f); lineTo(5f, 19f)
            }
        }
    }

    // New icons for Daily Plan Navigator
    val quiz: ImageVector by lazy {
        glyph("porsche_quiz") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 9f); moveTo(8f, 9f); lineTo(12f, 13f); lineTo(16f, 9f) }
            strokePath { moveTo(12f, 9f); lineTo(12f, 21f) }
            circle(12f, 21f, 2f)
        }
    }

    val write: ImageVector by lazy {
        glyph("porsche_write") {
            strokePath { moveTo(4f, 19f); lineTo(4f, 5f); curveTo(4f, 3f, 6f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(20f, 19f); lineTo(20f, 5f); curveTo(20f, 3f, 18f, 3f, 12f, 3f); lineTo(12f, 1f) }
            strokePath { moveTo(8f, 11f); lineTo(16f, 11f); moveTo(8f, 14f); lineTo(14f, 14f) }
        }
    }

    val listen: ImageVector by lazy {
        glyph("porsche_listen") {
            strokePath { moveTo(4f, 8f); lineTo(7f, 8f); lineTo(11f, 5f); lineTo(11f, 19f); lineTo(7f, 16f); lineTo(4f, 16f); close() }
            strokePath { moveTo(14f, 9f); curveTo(16f, 10f, 16f, 14f, 14f, 15f); moveTo(16f, 6f); curveTo(20f, 9f, 20f, 15f, 16f, 18f) }
            circle(7.5f, 12f, 1f)
        }
    }

    val srs: ImageVector by lazy {
        glyph("porsche_srs") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(12f, 5f); lineTo(12f, 19f) }
            strokePath { moveTo(5f, 12f); lineTo(19f, 12f) }
            circle(12f, 12f, 3f)
        }
    }

    val repo: ImageVector by lazy {
        glyph("porsche_repo") {
            strokePath { moveTo(6f, 4f); lineTo(18f, 4f); lineTo(22f, 8f); lineTo(22f, 16f); lineTo(18f, 20f); lineTo(6f, 20f); lineTo(2f, 16f); lineTo(2f, 8f); close() }
            strokePath { moveTo(6f, 8f); lineTo(6f, 16f); moveTo(10f, 8f); lineTo(10f, 16f); moveTo(14f, 8f); lineTo(14f, 16f) }
        }
    }

    val tactical: ImageVector by lazy {
        glyph("porsche_tactical") {
            strokePath { moveTo(12f, 3f); lineTo(12f, 15f); moveTo(4f, 15f); lineTo(20f, 15f) }
            strokePath { moveTo(4f, 9f); lineTo(20f, 9f); moveTo(6f, 9f); lineTo(6f, 3f); moveTo(18f, 9f); lineTo(18f, 3f) }
            circle(12f, 18f, 3f)
        }
    }

    val transfer: ImageVector by lazy {
        glyph("porsche_transfer") {
            strokePath { moveTo(4f, 12f); lineTo(20f, 12f) }
            strokePath { moveTo(14f, 6f); lineTo(20f, 12f); lineTo(14f, 18f) }
            strokePath { moveTo(10f, 12f); lineTo(10f, 6f); moveTo(10f, 12f); lineTo(10f, 18f) }
        }
    }

    val pin: ImageVector by lazy {
        glyph("porsche_pin") {
            strokePath { moveTo(12f, 3f); curveTo(12f, 1f, 14f, 1f, 14f, 3f); lineTo(14f, 14f); curveTo(14f, 16f, 12f, 18f, 12f, 18f); curveTo(12f, 18f, 10f, 16f, 10f, 14f); lineTo(10f, 3f); curveTo(10f, 1f, 12f, 1f, 12f, 3f); close() }
            circle(12f, 10f, 2f)
        }
    }

    val swap_vertical: ImageVector by lazy {
        glyph("porsche_swap_vertical") {
            strokePath { moveTo(7f, 14f); lineTo(12f, 19f); lineTo(17f, 14f) }
            strokePath { moveTo(7f, 10f); lineTo(12f, 5f); lineTo(17f, 10f) }
            strokePath { moveTo(7f, 14f); lineTo(17f, 14f); moveTo(7f, 10f); lineTo(17f, 10f) }
        }
    }

    val chevron_up: ImageVector by lazy {
        glyph("porsche_chevron_up") {
            strokePath { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
        }
    }

    val chevron_down: ImageVector by lazy {
        glyph("porsche_chevron_down") {
            strokePath { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }

    val chevron_left: ImageVector by lazy {
        glyph("porsche_chevron_left") {
            strokePath { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
        }
    }

    val adaptation: ImageVector by lazy {
        glyph("porsche_adaptation") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(12f, 3f); lineTo(12f, 7f); moveTo(12f, 17f); lineTo(12f, 21f) }
            strokePath { moveTo(3f, 12f); lineTo(7f, 12f); moveTo(17f, 12f); lineTo(21f, 12f) }
            strokePath { moveTo(6f, 6f); lineTo(10f, 10f); moveTo(14f, 10f); lineTo(18f, 6f) }
            strokePath { moveTo(6f, 18f); lineTo(10f, 14f); moveTo(14f, 14f); lineTo(18f, 18f) }
        }
    }

    val timer: ImageVector by lazy {
        glyph("porsche_timer") {
            circle(12f, 12f, 9f)
            strokePath { moveTo(12f, 12f); lineTo(12f, 6f); lineTo(17f, 10f) }
            strokePath { moveTo(12f, 12f); lineTo(16f, 15f) }
        }
    }

    val search: ImageVector by lazy {
        glyph("porsche_search") {
            circle(10f, 10f, 6f)
            strokePath { moveTo(16f, 16f); lineTo(21f, 21f) }
        }
    }

    val play: ImageVector by lazy {
        glyph("porsche_play") {
            strokePath { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
        }
    }

    val commander: ImageVector by lazy {
        glyph("porsche_commander") {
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

    private fun ImageVector.Builder.strokePath(
        lineWidth: Float = 1.5f,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = lineWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private fun ImageVector.Builder.circle(cx: Float, cy: Float, radius: Float, lineWidth: Float = 1.5f) {
        strokePath(lineWidth) {
            moveTo(cx + radius, cy)
            curveTo(cx + radius, cy + radius * 0.55f, cx + radius * 0.55f, cy + radius, cx, cy + radius)
            curveTo(cx - radius * 0.55f, cy + radius, cx - radius, cy + radius * 0.55f, cx - radius, cy)
            curveTo(cx - radius, cy - radius * 0.55f, cx - radius * 0.55f, cy - radius, cx, cy - radius)
            curveTo(cx + radius * 0.55f, cy - radius, cx + radius, cy - radius * 0.55f, cx + radius, cy)
            close()
        }
    }
}
