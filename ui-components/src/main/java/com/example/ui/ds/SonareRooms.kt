package com.example.ui.ds

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.guardedAnimateFloat

/**
 * Room colour worlds (owner decision, Andrés 12 Dec 2026, decision card "a colour per room"): each
 * practice room has its own colour world like the editorial mockups, and violet stays the app's
 * connecting thread (dock, buttons, focus). A world paints the room's stage (backdrop wash, cover
 * scrim, hero glow, one signature line); controls and text keep the shared tokens.
 *
 * [deep] is the stage floor tint, [glow] the light field, [ink] the signature colour for large
 * display type, rules and drop caps (never body text). [ink] reaches 4.5:1 on [SonareColor.Canvas].
 */
class SonareRoomWorld(val name: String, val deep: Color, val glow: Color, val ink: Color)

object SonareRooms {
    /** Lesen: ember red, the reading-room lamp. */
    val Lesen = SonareRoomWorld("Lesen", deep = Color(0xFF2A0A0C), glow = Color(0xFFC8302A), ink = Color(0xFFFF6B5E))

    /** Sprechen: magenta, a live voice. */
    val Sprechen = SonareRoomWorld("Sprechen", deep = Color(0xFF26071F), glow = Color(0xFFD23C9A), ink = Color(0xFFFF7FC8))

    /** Hören: deep harbour blue. */
    val Hoeren = SonareRoomWorld("Hören", deep = Color(0xFF070F33), glow = Color(0xFF2F4BE0), ink = Color(0xFF8FA6FF))

    /** Schreiben: the app's own violet (the connecting thread). */
    val Schreiben = SonareRoomWorld("Schreiben", deep = SonareColor.Top, glow = SonareColor.Accent, ink = SonareColor.AccentText)

    val all = listOf(Lesen, Sprechen, Hoeren, Schreiben)
}

/** The room world for a skill accent; null for accents without a room (exams, hubs). */
fun SonareRooms.forAccent(accent: SkillAccent): SonareRoomWorld? = when {
    accent === SkillAccent.Lesen -> Lesen
    accent === SkillAccent.Sprechen -> Sprechen
    accent === SkillAccent.Hoeren -> Hoeren
    accent === SkillAccent.Schreiben -> Schreiben
    else -> null
}

/**
 * The room world as a full-screen wash for screens that are not built on ImmersiveBackdrop (Podcasts,
 * readers): the deep tint rises from the top, one wide light field in the room's glow and the signature
 * ink rule. The lower part returns to [base] so text keeps the shared contrast.
 */
@androidx.compose.runtime.Composable
fun SonareRoomStage(world: SonareRoomWorld, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, base: Color = SonareColor.Canvas) {
    androidx.compose.foundation.Canvas(modifier) {
        drawRect(base)
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to world.deep, 0.4f to world.deep.copy(alpha = 0.55f), 0.75f to base
            )
        )
        drawRect(
            androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(world.glow.copy(alpha = 0.36f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.8f, size.height * 0.05f),
                radius = size.width * 0.95f
            )
        )
        drawRect(world.ink.copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
    }
}

/**
 * Voice orb (editorial rebuild 12 Dec 2026, owner reference "Mockups v2" Sprechen): a glowing sphere in the
 * room's colour with a thin halo ring. While [active] (listening) it breathes; static renders and
 * reduced motion show one still frame. Decorative: no semantics.
 */
@androidx.compose.runtime.Composable
fun SonareVoiceOrb(world: SonareRoomWorld, active: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val live = active && LocalSonareReveal.current && !com.example.ui.theme.renderAnimationsStatic
    val pulse: androidx.compose.runtime.State<Float> = if (live) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "voice_orb").guardedAnimateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "voice_orb_pulse"
        )
    } else androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
    androidx.compose.foundation.Canvas(modifier) {
        val c = center
        val r = size.minDimension * 0.30f * (1f + 0.06f * pulse.value)
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(world.glow.copy(alpha = 0.55f), Color.Transparent), center = c, radius = size.minDimension * 0.5f
            ),
            radius = size.minDimension * 0.5f, center = c
        )
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(world.ink, world.glow, world.deep), center = androidx.compose.ui.geometry.Offset(c.x - r * 0.3f, c.y - r * 0.35f), radius = r * 1.4f
            ),
            radius = r, center = c
        )
        drawCircle(
            Color.White.copy(alpha = 0.55f - 0.25f * pulse.value), radius = r * (1.22f + 0.12f * pulse.value), center = c,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )
    }
}

