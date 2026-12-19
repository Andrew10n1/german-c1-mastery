package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.ds.Immersive
import com.example.ui.ds.pressScale

internal enum class WritingRoomChapter(val position: Float) {
    PROMPTS(0f), DRAFT(.53f), REVISION(.67f), SENDING(.82f), FEEDBACK(1f), RETRY(.44f)
}

/** One writing desk and one Back control from prompt selection through assessment states. */
@Composable
internal fun EditorialWritingRoom(
    position: Float,
    onBack: () -> Unit,
    backTag: String = "writing_back_btn",
    content: @Composable () -> Unit,
) {
    val chapter = rememberSonareCinematicChapter(.12f + .73f * position.coerceIn(0f, 1f))
    val compact = LocalDensity.current.fontScale > 1.2f
    EditorialPinnedPracticeRoom(backTag, onBack, artwork = {
        Box(Modifier.matchParentSize().statusBarsPadding()) {
            val photograph = com.example.uicomponents.R.drawable.topic_gesellschaft
            val opacity = if (compact) .43f else .80f
            // CC0 Stadtbibliothek Stuttgart interior, app credits §1b. It stays on the same
            // moving plane when changing tasks; ink and writing controls never inherit its motion.
            val stageHeight = if (compact) 157.dp else 236.dp
            Box(Modifier.padding(top = 58.dp).fillMaxWidth().height(stageHeight)) {
                SonareCinematicBay(chapter, stageHeight, opacity,
                    modifier = Modifier.padding(horizontal = 12.dp), photoRes = photograph,
                    surfaceTag = "writing_room_scene", textLegibilityFade = .88f)
                WritingDeskPlanes(chapter, Modifier.matchParentSize().padding(horizontal = 12.dp), compact)
                // Fade the foreground edge of the picture, not the fixed headline or controls.
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                    0f to Immersive.Base.copy(alpha = .85f),
                    .39f to Immersive.Base.copy(alpha = .70f),
                    .65f to Immersive.Base.copy(alpha = .24f),
                    .92f to Color.Transparent
                )))
            }
        }
    }, content = content)
}

/** Procedural paper above the room's distant backdrop; no controls or text move with it. */
@Composable
internal fun WritingDeskPlanes(chapter: State<Float>, modifier: Modifier, compact: Boolean) {
    Canvas(modifier.clip(RoundedCornerShape(25.dp))) {
        val depth = chapter.value.coerceIn(0f, 1f)
        val ink = Color(0xFFD6B995)
        val visibility = if (compact) .56f else .90f
        val right = size.width * (.77f + .055f * depth)
        val center = Offset(right, size.height * (.46f + .035f * depth))
        val page = Size(size.width * .29f, size.height * .56f)
        val radius = CornerRadius(8.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(listOf(ink.copy(alpha = .19f * visibility), Color.Transparent), center, size.width * .29f),
            radius = size.width * .29f,
            center = center,
        )
        // The notebook passes in front of both sheets. Opaque faces, rather than an opacity
        // blend between pictures, make the near and far edges visible during the same beat.
        rotate(-16f + depth * 6f, center) {
            drawRoundRect(Color(0xFF322D44), Offset(center.x - page.width * .67f, center.y - page.height * .47f), page, radius)
        }
        rotate(11f - depth * 9f, center) {
            val edge = Offset(center.x - page.width * .45f, center.y - page.height * .45f)
            drawRoundRect(Color(0xFF131320), edge + Offset(0f, 5.dp.toPx()), page, radius)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF544957), Color(0xFF252234)), edge, edge + Offset(page.width, page.height)),
                topLeft = edge, size = page, cornerRadius = radius,
            )
            val margin = edge.x + page.width * .20f
            drawLine(ink.copy(alpha = .52f * visibility), Offset(margin, edge.y + page.height * .16f),
                Offset(margin, edge.y + page.height * .79f), strokeWidth = 1.dp.toPx())
            repeat(5) { line ->
                val y = edge.y + page.height * (.25f + line * .115f)
                drawLine(ink.copy(alpha = .32f * visibility), Offset(margin + page.width * .09f, y),
                    Offset(edge.x + page.width * if (line == 4) .63f else .85f, y), strokeWidth = 1.dp.toPx())
            }
        }
        drawRect(Brush.verticalGradient(.42f to Color.Transparent, .76f to Immersive.Base.copy(alpha = .32f), 1f to Immersive.Base))
        if (compact) drawRect(Immersive.Base.copy(alpha = .42f))
    }
}

@Composable
internal fun EditorialPinnedPracticeRoom(
    backTag: String,
    onBack: () -> Unit,
    artwork: @Composable BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) = EditorialPinnedPracticeRoom(backTag, onBack, backVisible = true, artwork = artwork, content = content)

@Composable
internal fun EditorialPinnedPracticeRoom(
    backTag: String,
    onBack: () -> Unit,
    backVisible: Boolean,
    artwork: @Composable BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Immersive.Base)) {
        artwork()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            if (backVisible) Box(Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp)) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2)
                    .pressScale(onBack).testTag(backTag), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                }
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }
}
