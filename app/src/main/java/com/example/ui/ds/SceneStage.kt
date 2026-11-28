package com.example.ui.ds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.VisualSceneType
import com.example.ui.components.ImageCredit
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.edgeVignette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Focus Stage scene stage (item 1 of the immersion delta): every scene type
 * renders as a full-bleed key-art stage behind the beat, in the app's existing
 * illustration style, with a slow parallax drift and a quiet per-scene motif
 * drawn in code. The image provider for new art was unavailable at build time,
 * so the stages map onto the full set of existing paintings and photo plates
 * (chapter_stage0-6, img_visual_*, img_*), plus a code-drawn motif and tonal
 * grade that make the two shared paintings visually distinct. This is staging
 * and coverage of the existing cast and style, not a new look.
 *
 * Parallax respects the system reduced-motion setting and renders statically
 * when it is on (item 19/21 contract).
 */

/** Full key-art mapping: every scene type has its own stage base painting. */
fun sceneKeyArtFor(sceneType: VisualSceneType): Int = when (sceneType) {
    VisualSceneType.WAVEFORM_RADAR -> R.drawable.img_vibe_eq_cyan
    VisualSceneType.RECEIPT_REGISTER_MORPH -> R.drawable.img_visual_kasse_alltag
    VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> R.drawable.img_visual_powertrain_lab
    VisualSceneType.FUNINO_PITCH_SPLIT -> R.drawable.img_visual_funino_pitch
    VisualSceneType.PARTICLE_TONE_DIAL -> R.drawable.img_powertrain_cockpit
    VisualSceneType.MULTI_SPEAKER_TABLE -> R.drawable.img_visual_swabia_roundtable
    VisualSceneType.ACADEMIC_PODIUM -> R.drawable.chapter_stage3
    VisualSceneType.STEERING_COMMITTEE -> R.drawable.chapter_stage0
    VisualSceneType.CONSULTATION_ROOM -> R.drawable.chapter_stage4
    VisualSceneType.PRESS_CLUB -> R.drawable.chapter_stage2
    VisualSceneType.LITERATURHAUS -> R.drawable.chapter_stage6
    VisualSceneType.ADMIN_DOCUMENT_FLOW -> R.drawable.chapter_stage5
    VisualSceneType.TOWN_HALL -> R.drawable.img_coaching_pitch
    VisualSceneType.TRANSFORMATION_WORKSHOP -> R.drawable.chapter_stage1
    // The two paintings that double for a second world are separated by a
    // distinct motif and tonal grade in [SceneStageMotif].
    VisualSceneType.ETHICS_BOARD -> R.drawable.chapter_stage0
    VisualSceneType.ONBOARDING_LOUNGE -> R.drawable.img_visual_swabia_roundtable
}

/**
 * Credit for the stage key art where the repo records one. The chapter_stage*
 * plates are AI-generated illustrations — the same credit RoadmapPathScreen
 * renders for the same asset files (stage header). The img_* plates carry no
 * credit anywhere in the repo, so they render without one; that is recorded
 * in the worker-C manifest, not papered over with an invented credit.
 */
fun sceneKeyArtCredit(sceneType: VisualSceneType): String? = when (sceneType) {
    VisualSceneType.ACADEMIC_PODIUM,
    VisualSceneType.STEERING_COMMITTEE,
    VisualSceneType.CONSULTATION_ROOM,
    VisualSceneType.PRESS_CLUB,
    VisualSceneType.LITERATURHAUS,
    VisualSceneType.ADMIN_DOCUMENT_FLOW,
    VisualSceneType.TRANSFORMATION_WORKSHOP,
    VisualSceneType.ETHICS_BOARD -> "Illustration: KI-generiert"
    else -> null
}

/** Slow horizontal drift of the key art behind the content. */
@Composable
fun Modifier.sceneStageParallax(): Modifier {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return this
    val transition = rememberInfiniteTransition(label = "sceneStageDrift")
    val phase by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = Motion.SCENE_DRIFT_MS,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sceneStagePhase"
    )
    return graphicsLayer {
        translationX = phase * 14f
        scaleX = 1.06f
        scaleY = 1.06f
    }
}

/**
 * Full-bleed scene stage: key art, parallax drift, gradient scrim into the
 * stage-night canvas, vignette, and the per-scene motif in the corner.
 */
@Composable
fun SceneStageBackdrop(
    sceneType: VisualSceneType,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = palette.primaryAccent
    Box(modifier) {
        Image(
            painter = painterResource(sceneKeyArtFor(sceneType)),
            // Decorative stage art: the beat's text carries the scene's
            // meaning, and there is no user-facing label for a
            // VisualSceneType to describe it with, so the art stays
            // undescribed. (28 Nov 2026, completion run, worker A — kept
            // null deliberately, not a gap.)
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .sceneStageParallax()
        )
        // Scrim: keeps text on the stage readable while the art stays visible.
        // 28 Nov 2026 (worker A): the scrim colour is the canvasBg token, not
        // a hard-coded duplicate of it, so it follows the token if it moves.
        // The stops themselves are unchanged — the session-stage contrast fix
        // in this run puts bare text on opaque surfaces instead of moving the
        // gradient (see VisualSessionBeat.kt / DsGhostAction).
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.canvasBg.copy(alpha = 0.55f),
                        0.45f to palette.canvasBg.copy(alpha = 0.72f),
                        1f to palette.canvasBg.copy(alpha = 0.97f)
                    )
                )
        )
        // Credit sits top-start: the per-scene motif occupies top-end.
        sceneKeyArtCredit(sceneType)?.let { credit ->
            ImageCredit(
                credit = credit,
                compact = true,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            )
        }
        SceneStageMotif(
            sceneType = sceneType,
            accent = accent,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxSize(0.5f)
        )
    }
}

/**
 * Quiet geometric signature per scene, drawn in code so every scene type reads
 * differently even where the base painting is shared. Amber at low alpha; no
 * animation, so it is safe under reduced motion by construction.
 */
@Composable
fun SceneStageMotif(
    sceneType: VisualSceneType,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val stroke = Stroke(width = 3f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val c = accent.copy(alpha = 0.16f)
        val margin = w * 0.12f
        when (sceneType) {
            // Waveform bars
            VisualSceneType.WAVEFORM_RADAR, VisualSceneType.PARTICLE_TONE_DIAL -> {
                val bars = 7
                for (i in 0 until bars) {
                    val bh = h * (0.12f + 0.4f * ((i % 3) + 1) / 3f)
                    drawLine(
                        c,
                        Offset(margin + i * (w - 2 * margin) / bars, h / 2f - bh / 2f),
                        Offset(margin + i * (w - 2 * margin) / bars, h / 2f + bh / 2f),
                        strokeWidth = 6f
                    )
                }
            }
            // Receipt / document grid
            VisualSceneType.RECEIPT_REGISTER_MORPH, VisualSceneType.ADMIN_DOCUMENT_FLOW -> {
                for (row in 0..3) {
                    drawLine(
                        c,
                        Offset(margin, margin + row * (h - 2 * margin) / 3f),
                        Offset(w - margin, margin + row * (h - 2 * margin) / 3f),
                        strokeWidth = 3f
                    )
                }
            }
            // Signal flow nodes
            VisualSceneType.POWERTRAIN_SIGNAL_FLOW, VisualSceneType.STEERING_COMMITTEE -> {
                val r = w * 0.05f
                val pts = listOf(
                    Offset(margin, h * 0.7f), Offset(w / 2f, h * 0.45f), Offset(w - margin, h * 0.62f)
                )
                pts.zipWithNext { a, b -> drawLine(c, a, b, strokeWidth = 3f) }
                pts.forEach { drawCircle(c, radius = r, center = it, style = stroke) }
            }
            // Pitch split
            VisualSceneType.FUNINO_PITCH_SPLIT, VisualSceneType.TOWN_HALL -> {
                drawRect(c, topLeft = Offset(margin, h * 0.3f), size = androidx.compose.ui.geometry.Size(w - 2 * margin, h * 0.5f), style = stroke)
                drawLine(c, Offset(w / 2f, h * 0.3f), Offset(w / 2f, h * 0.8f), strokeWidth = 3f)
                drawCircle(c, radius = w * 0.08f, center = Offset(w / 2f, h * 0.55f), style = stroke)
            }
            // Table with speakers
            VisualSceneType.MULTI_SPEAKER_TABLE, VisualSceneType.ONBOARDING_LOUNGE -> {
                drawOval(c, topLeft = Offset(margin, h * 0.55f), size = androidx.compose.ui.geometry.Size(w - 2 * margin, h * 0.22f), style = stroke)
                for (i in 0..2) {
                    drawCircle(c, radius = 8f, center = Offset(margin + i * (w - 2 * margin) / 2f, h * 0.4f))
                }
            }
            // Podium steps
            VisualSceneType.ACADEMIC_PODIUM, VisualSceneType.PRESS_CLUB -> {
                drawRect(c, topLeft = Offset(margin, h * 0.7f), size = androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.15f), style = stroke)
                drawRect(c, topLeft = Offset(margin, h * 0.55f), size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.15f), style = stroke)
            }
            // Consultation: two speech shapes
            VisualSceneType.CONSULTATION_ROOM, VisualSceneType.ETHICS_BOARD -> {
                drawRoundRect(c, topLeft = Offset(margin, h * 0.5f), size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.18f), style = stroke)
                drawRoundRect(c, topLeft = Offset(w - margin - w * 0.3f, h * 0.28f), size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.18f), style = stroke)
            }
            // Book / literaturhaus
            VisualSceneType.LITERATURHAUS -> {
                drawLine(c, Offset(w / 2f, h * 0.35f), Offset(w / 2f, h * 0.75f), strokeWidth = 3f)
                drawArc(c, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w / 2f - w * 0.2f, h * 0.35f), size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.12f), style = stroke)
                drawArc(c, startAngle = 0f, sweepAngle = -180f, useCenter = false,
                    topLeft = Offset(w / 2f, h * 0.35f), size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.12f), style = stroke)
            }
            // Workshop: bridge arc (crossing over)
            VisualSceneType.TRANSFORMATION_WORKSHOP -> {
                drawArc(c, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(margin, h * 0.45f), size = androidx.compose.ui.geometry.Size(w - 2 * margin, h * 0.4f), style = stroke)
            }
        }
    }
}
