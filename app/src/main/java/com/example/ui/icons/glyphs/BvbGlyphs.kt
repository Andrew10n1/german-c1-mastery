package com.example.ui.icons.glyphs

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object BvbGlyphs {
    val learn: ImageVector by lazy {
        glyph("bvb_learn") {
            fillPath {
                moveTo(3f, 5f); lineTo(11f, 6f); lineTo(11f, 20f); lineTo(3f, 18f); close()
                moveTo(13f, 6f); lineTo(21f, 5f); lineTo(21f, 18f); lineTo(13f, 20f); close()
            }
            fillPath { moveTo(5f, 8f); lineTo(9f, 9f); lineTo(9f, 10f); lineTo(5f, 9f); close(); moveTo(15f, 9f); lineTo(19f, 8f); lineTo(19f, 9f); lineTo(15f, 10f); close() }
        }
    }

    val explore: ImageVector by lazy {
        glyph("bvb_explore") {
            fillPath(pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.5f, 2f, 2f, 6.5f, 2f, 12f)
                curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f)
                curveTo(17.5f, 22f, 22f, 17.5f, 22f, 12f)
                curveTo(22f, 6.5f, 17.5f, 2f, 12f, 2f)
                close()
                moveTo(12f, 5f); curveTo(16f, 7f, 16f, 17f, 12f, 19f); curveTo(8f, 17f, 8f, 7f, 12f, 5f); close()
                moveTo(3f, 11f); lineTo(21f, 11f); lineTo(21f, 13f); lineTo(3f, 13f); close()
            }
        }
    }

    val speak: ImageVector by lazy {
        glyph("bvb_speak") {
            fillPath(pathFillType = PathFillType.EvenOdd) {
                moveTo(4f, 4f); lineTo(20f, 4f); curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f); lineTo(22f, 15f); curveTo(22f, 16.1f, 21.1f, 17f, 20f, 17f); lineTo(12f, 17f); lineTo(6f, 22f); lineTo(7f, 17f); lineTo(4f, 17f); curveTo(2.9f, 17f, 2f, 16.1f, 2f, 15f); lineTo(2f, 6f); curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f); close()
                moveTo(5f, 10f); lineTo(19f, 10f); lineTo(19f, 12f); lineTo(5f, 12f); close()
            }
        }
    }

    val progress: ImageVector by lazy {
        glyph("bvb_progress") {
            fillPath {
                moveTo(3f, 13f); lineTo(8f, 13f); lineTo(8f, 15f); lineTo(3f, 15f); close()
                moveTo(3f, 17f); lineTo(8f, 17f); lineTo(8f, 20f); lineTo(3f, 20f); close()
                moveTo(10f, 8f); lineTo(15f, 8f); lineTo(15f, 13f); lineTo(10f, 13f); close()
                moveTo(10f, 15f); lineTo(15f, 15f); lineTo(15f, 20f); lineTo(10f, 20f); close()
                moveTo(17f, 4f); lineTo(22f, 4f); lineTo(22f, 11f); lineTo(17f, 11f); close()
                moveTo(17f, 13f); lineTo(22f, 13f); lineTo(22f, 20f); lineTo(17f, 20f); close()
            }
        }
    }

    val profile: ImageVector by lazy {
        glyph("bvb_profile") {
            fillPath {
                moveTo(12f, 2f); curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f); curveTo(6f, 11.3f, 8.7f, 14f, 12f, 14f); curveTo(15.3f, 14f, 18f, 11.3f, 18f, 8f); curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f); close()
                moveTo(3f, 21f); curveTo(3f, 16.5f, 6.5f, 14f, 12f, 14f); curveTo(17.5f, 14f, 21f, 16.5f, 21f, 21f); close()
            }
        }
    }

    val conversation: ImageVector by lazy {
        glyph("bvb_conversation") {
            fillPath {
                moveTo(3f, 4f); lineTo(14f, 4f); curveTo(15.1f, 4f, 16f, 4.9f, 16f, 6f); lineTo(16f, 12f); curveTo(16f, 13.1f, 15.1f, 14f, 14f, 14f); lineTo(8f, 14f); lineTo(4f, 17f); lineTo(5f, 14f); lineTo(3f, 14f); curveTo(1.9f, 14f, 1f, 13.1f, 1f, 12f); lineTo(1f, 6f); curveTo(1f, 4.9f, 1.9f, 4f, 3f, 4f); close()
                moveTo(13f, 10f); lineTo(20f, 10f); curveTo(21.7f, 10f, 23f, 11.3f, 23f, 13f); lineTo(23f, 17f); curveTo(23f, 18.7f, 21.7f, 20f, 20f, 20f); lineTo(17f, 20f); lineTo(14f, 22f); lineTo(15f, 19f); curveTo(13.5f, 18f, 13f, 17f, 13f, 15f); close()
            }
        }
    }

    val grammar: ImageVector by lazy {
        glyph("bvb_grammar") {
            fillPath {
                moveTo(3f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(3f, 10f); close()
                moveTo(14f, 4f); lineTo(21f, 4f); lineTo(21f, 10f); lineTo(14f, 10f); close()
                moveTo(3f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(3f, 20f); close()
                moveTo(14f, 14f); lineTo(21f, 14f); lineTo(21f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val vocabulary: ImageVector by lazy {
        glyph("bvb_vocabulary") {
            fillPath {
                moveTo(8f, 3f); lineTo(16f, 3f); lineTo(16f, 9f); lineTo(8f, 9f); close()
                moveTo(3f, 12f); lineTo(10f, 12f); lineTo(10f, 20f); lineTo(3f, 20f); close()
                moveTo(14f, 12f); lineTo(21f, 12f); lineTo(21f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val listening: ImageVector by lazy {
        glyph("bvb_listening") {
            fillPath {
                moveTo(3f, 9f); lineTo(7f, 9f); lineTo(13f, 4f); lineTo(13f, 20f); lineTo(7f, 15f); lineTo(3f, 15f); close()
                moveTo(15f, 8f); curveTo(19f, 10f, 19f, 14f, 15f, 16f); lineTo(15f, 13f); curveTo(17f, 12f, 17f, 12f, 15f, 11f); close()
                moveTo(17f, 5f); curveTo(23f, 8f, 23f, 16f, 17f, 19f); lineTo(17f, 16f); curveTo(20f, 14f, 20f, 10f, 17f, 8f); close()
            }
        }
    }

    val reading: ImageVector by lazy {
        glyph("bvb_reading") {
            fillPath {
                moveTo(12f, 6f); curveTo(9f, 3f, 5f, 3f, 2f, 5f); lineTo(2f, 19f); curveTo(6f, 17f, 9f, 18f, 12f, 21f); close()
                moveTo(12f, 6f); curveTo(15f, 3f, 19f, 3f, 22f, 5f); lineTo(22f, 19f); curveTo(18f, 17f, 15f, 18f, 12f, 21f); close()
                moveTo(11f, 7f); lineTo(13f, 7f); lineTo(13f, 19f); lineTo(11f, 19f); close()
            }
        }
    }

    val writing: ImageVector by lazy {
        glyph("bvb_writing") {
            fillPath {
                moveTo(5f, 18f); lineTo(17f, 6f); lineTo(21f, 10f); lineTo(9f, 22f); lineTo(4f, 23f); close()
                moveTo(16f, 7f); lineTo(18f, 5f); curveTo(18.6f, 4.4f, 19.4f, 4.4f, 20f, 5f); lineTo(21f, 6f); curveTo(21.6f, 6.6f, 21.6f, 7.4f, 21f, 8f); lineTo(19f, 10f); close()
            }
        }
    }

    val mission: ImageVector by lazy {
        glyph("bvb_mission") {
            fillPath(pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.5f, 2f, 2f, 6.5f, 2f, 12f)
                curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f)
                curveTo(17.5f, 22f, 22f, 17.5f, 22f, 12f)
                curveTo(22f, 6.5f, 17.5f, 2f, 12f, 2f)
                close()
                moveTo(5f, 11f); curveTo(7f, 9.5f, 9f, 9f, 12f, 9f); curveTo(15f, 9f, 17f, 9.5f, 19f, 11f); lineTo(19f, 13f); curveTo(17f, 14.5f, 15f, 15f, 12f, 15f); curveTo(9f, 15f, 7f, 14.5f, 5f, 13f); close()
            }
        }
    }

    val streak: ImageVector by lazy {
        glyph("bvb_streak") {
            fillPath {
                moveTo(3f, 20f); curveTo(2f, 16f, 4f, 11f, 9f, 8f); curveTo(9f, 12f, 11f, 13f, 13f, 10f); curveTo(16f, 6f, 17f, 4f, 16f, 2f); curveTo(22f, 7f, 23f, 14f, 19f, 19f); curveTo(15f, 24f, 6f, 23f, 3f, 20f); close()
                moveTo(9f, 20f); curveTo(8f, 17f, 10f, 14f, 13f, 13f); curveTo(13f, 16f, 15f, 17f, 16f, 19f); curveTo(15f, 22f, 11f, 22f, 9f, 20f); close()
            }
        }
    }

    val settings: ImageVector by lazy {
        glyph("bvb_settings") {
            fillPath(pathFillType = PathFillType.EvenOdd) {
                moveTo(10f, 2f); lineTo(14f, 2f); lineTo(15f, 5f); lineTo(18f, 6f); lineTo(21f, 5f); lineTo(23f, 9f); lineTo(20f, 11f); lineTo(20f, 14f); lineTo(23f, 16f); lineTo(21f, 20f); lineTo(18f, 19f); lineTo(15f, 20f); lineTo(14f, 23f); lineTo(10f, 23f); lineTo(9f, 20f); lineTo(6f, 19f); lineTo(3f, 20f); lineTo(1f, 16f); lineTo(4f, 14f); lineTo(4f, 11f); lineTo(1f, 9f); lineTo(3f, 5f); lineTo(6f, 6f); lineTo(9f, 5f); close()
                moveTo(12f, 8f); curveTo(9.8f, 8f, 8f, 9.8f, 8f, 12f); curveTo(8f, 14.2f, 9.8f, 16f, 12f, 16f); curveTo(14.2f, 16f, 16f, 14.2f, 16f, 12f); curveTo(16f, 9.8f, 14.2f, 8f, 12f, 8f); close()
            }
        }
    }

    // New icons for Daily Plan Navigator
    val quiz: ImageVector by lazy {
        glyph("bvb_quiz") {
            fillPath {
                moveTo(10f, 3f); lineTo(14f, 3f); lineTo(14f, 9f); lineTo(10f, 9f); close()
                moveTo(8f, 9f); lineTo(12f, 13f); lineTo(16f, 9f); lineTo(12f, 5f); close()
                moveTo(12f, 13f); lineTo(12f, 21f)
                moveTo(10f, 21f); lineTo(14f, 21f); lineTo(14f, 23f); lineTo(10f, 23f); close()
            }
        }
    }

    val write: ImageVector by lazy {
        glyph("bvb_write") {
            fillPath {
                moveTo(4f, 19f); lineTo(4f, 5f); curveTo(4f, 3f, 6f, 3f, 12f, 3f); lineTo(12f, 1f)
                moveTo(20f, 19f); lineTo(20f, 5f); curveTo(20f, 3f, 18f, 3f, 12f, 3f); lineTo(12f, 1f)
                moveTo(8f, 11f); lineTo(16f, 11f); moveTo(8f, 14f); lineTo(14f, 14f)
            }
        }
    }

    val listen: ImageVector by lazy {
        glyph("bvb_listen") {
            fillPath {
                moveTo(3f, 9f); lineTo(7f, 9f); lineTo(13f, 4f); lineTo(13f, 20f); lineTo(7f, 15f); lineTo(3f, 15f); close()
                moveTo(15f, 8f); curveTo(19f, 10f, 19f, 14f, 15f, 16f); lineTo(15f, 13f); curveTo(17f, 12f, 17f, 12f, 15f, 11f); close()
                moveTo(17f, 5f); curveTo(23f, 8f, 23f, 16f, 17f, 19f); lineTo(17f, 16f); curveTo(20f, 14f, 20f, 10f, 17f, 8f); close()
            }
        }
    }

    val srs: ImageVector by lazy {
        glyph("bvb_srs") {
            fillPath {
                moveTo(3f, 12f); lineTo(21f, 12f)
                moveTo(12f, 3f); lineTo(12f, 21f)
                moveTo(7f, 7f); lineTo(17f, 17f)
                moveTo(7f, 17f); lineTo(17f, 7f)
            }
        }
    }

    val repo: ImageVector by lazy {
        glyph("bvb_repo") {
            fillPath {
                moveTo(6f, 4f); lineTo(18f, 4f); lineTo(22f, 8f); lineTo(22f, 16f); lineTo(18f, 20f); lineTo(6f, 20f); lineTo(2f, 16f); lineTo(2f, 8f); close()
                moveTo(6f, 8f); lineTo(6f, 16f); moveTo(10f, 8f); lineTo(10f, 16f); moveTo(14f, 8f); lineTo(14f, 16f)
            }
        }
    }

    val tactical: ImageVector by lazy {
        glyph("bvb_tactical") {
            fillPath {
                moveTo(12f, 3f); lineTo(12f, 15f); moveTo(4f, 15f); lineTo(20f, 15f)
                moveTo(4f, 9f); lineTo(20f, 9f); moveTo(6f, 9f); lineTo(6f, 3f); moveTo(18f, 9f); lineTo(18f, 3f)
                moveTo(9f, 18f); lineTo(15f, 18f); moveTo(12f, 18f); lineTo(12f, 21f)
            }
        }
    }

    val transfer: ImageVector by lazy {
        glyph("bvb_transfer") {
            fillPath {
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(14f, 6f); lineTo(20f, 12f); lineTo(14f, 18f)
                moveTo(10f, 12f); lineTo(10f, 6f); moveTo(10f, 12f); lineTo(10f, 18f)
            }
        }
    }

    val pin: ImageVector by lazy {
        glyph("bvb_pin") {
            fillPath {
                moveTo(12f, 3f); curveTo(12f, 1f, 14f, 1f, 14f, 3f); lineTo(14f, 14f); curveTo(14f, 16f, 12f, 18f, 12f, 18f); curveTo(12f, 18f, 10f, 16f, 10f, 14f); lineTo(10f, 3f); curveTo(10f, 1f, 12f, 1f, 12f, 3f); close()
                moveTo(10f, 9f); lineTo(14f, 9f); moveTo(12f, 7f); lineTo(12f, 11f)
            }
        }
    }

    val swap_vertical: ImageVector by lazy {
        glyph("bvb_swap_vertical") {
            fillPath {
                moveTo(7f, 14f); lineTo(12f, 19f); lineTo(17f, 14f)
                moveTo(7f, 10f); lineTo(12f, 5f); lineTo(17f, 10f)
                moveTo(7f, 14f); lineTo(17f, 14f); moveTo(7f, 10f); lineTo(17f, 10f)
            }
        }
    }

    val chevron_up: ImageVector by lazy {
        glyph("bvb_chevron_up") {
            fillPath {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val chevron_down: ImageVector by lazy {
        glyph("bvb_chevron_down") {
            fillPath {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val chevron_left: ImageVector by lazy {
        glyph("bvb_chevron_left") {
            fillPath {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val adaptation: ImageVector by lazy {
        glyph("bvb_adaptation") {
            fillPath {
                moveTo(3f, 12f); lineTo(21f, 12f)
                moveTo(12f, 3f); lineTo(12f, 21f)
                moveTo(6f, 6f); lineTo(10f, 10f); moveTo(14f, 10f); lineTo(18f, 6f)
                moveTo(6f, 18f); lineTo(10f, 14f); moveTo(14f, 14f); lineTo(18f, 18f)
            }
        }
    }

    val timer: ImageVector by lazy {
        glyph("bvb_timer") {
            fillPath {
                moveTo(12f, 3f); curveTo(8f, 3f, 5f, 6f, 5f, 12f); curveTo(5f, 18f, 8f, 21f, 12f, 21f); curveTo(16f, 21f, 19f, 18f, 19f, 12f); curveTo(19f, 6f, 16f, 3f, 12f, 3f); close()
                moveTo(12f, 12f); lineTo(12f, 6f); lineTo(17f, 10f)
                moveTo(12f, 12f); lineTo(16f, 15f)
            }
        }
    }

    val search: ImageVector by lazy {
        glyph("bvb_search") {
            fillPath {
                moveTo(10f, 10f); curveTo(13f, 10f, 16f, 13f, 16f, 16f); curveTo(16f, 19f, 13f, 22f, 10f, 22f); curveTo(7f, 22f, 4f, 19f, 4f, 16f); curveTo(4f, 13f, 7f, 10f, 10f, 10f); close()
                moveTo(16f, 16f); lineTo(21f, 21f)
            }
        }
    }

    val play: ImageVector by lazy {
        glyph("bvb_play") {
            fillPath {
                moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close()
            }
        }
    }

    val commander: ImageVector by lazy {
        glyph("bvb_commander") {
            fillPath {
                moveTo(12f, 3f); lineTo(12f, 9f)
                moveTo(4f, 9f); lineTo(20f, 9f)
                moveTo(4f, 9f); lineTo(6f, 13f); lineTo(10f, 9f); moveTo(14f, 9f); lineTo(18f, 13f); lineTo(20f, 9f)
                moveTo(7f, 18f); lineTo(17f, 18f); moveTo(10f, 15f); lineTo(10f, 21f); moveTo(14f, 15f); lineTo(14f, 21f)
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

    private fun ImageVector.Builder.fillPath(
        pathFillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = SolidColor(Color.Black),
            stroke = null,
            pathFillType = pathFillType,
            pathBuilder = block
        )
    }
}
