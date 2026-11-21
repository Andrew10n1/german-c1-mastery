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
