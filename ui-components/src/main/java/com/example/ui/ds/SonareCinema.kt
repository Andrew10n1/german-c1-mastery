package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Sonare Cinema (11 Dec 2026, premium redesign slice 1). Additive visual primitives for the dark
 * cinematic look: glass surfaces, accent glow, photo scrims and a hero wash. Same palette as
 * [SonareColor] (no new hues), so adopting them changes depth and atmosphere, not identity.
 * Nothing here animates; motion stays in [SonareMotion] and the reveal modifiers.
 */
object SonareCinema {
    /** Glass body: surface 2 at 72 % so a photo or glow behind still reads through. */
    val GlassFill: Color = SonareColor.Surface2.copy(alpha = 0.72f)

    /** Top highlight of a glass edge, fading to the normal hairline at the bottom. */
    val GlassRimTop: Color = Color.White.copy(alpha = 0.18f)
    val GlassRimBottom: Color = Color.White.copy(alpha = 0.05f)

    /** Photo scrim: clear at the top, deep canvas at the bottom, so type sits on the dark end. */
    val ScrimTop: Color = Color.Transparent
    val ScrimMid: Color = SonareColor.Canvas.copy(alpha = 0.35f)
    val ScrimBottom: Color = SonareColor.Canvas.copy(alpha = 0.94f)

    /** Brush for the glass rim (top-lit). */
    fun rimBrush(): Brush = Brush.verticalGradient(listOf(GlassRimTop, GlassRimBottom))

    /** Brush for a full-bleed photo scrim. */
    fun scrimBrush(): Brush = Brush.verticalGradient(
        0f to ScrimTop,
        0.55f to ScrimMid,
        1f to ScrimBottom
    )
}

/**
 * Glass surface: translucent fill plus a top-lit 1 dp rim. Use on docks, floating controls and cards
 * that sit over photography or the hero wash. [shape] defaults to the card radius.
 */
fun Modifier.sonareGlass(shape: Shape = SonareRadius.CardShape): Modifier =
    this
        .background(SonareCinema.GlassFill, shape)
        .border(1.dp, SonareCinema.rimBrush(), shape)

/**
 * Soft accent glow behind the node: a radial wash centred at ([centerX], [centerY]) as fractions of
 * the node size. Draws behind the content, so layout is untouched.
 */
fun Modifier.sonareGlow(
    color: Color = SonareColor.Accent,
    alpha: Float = 0.28f,
    centerX: Float = 0.5f,
    centerY: Float = 0.0f,
    radiusFraction: Float = 0.9f
): Modifier = drawBehind {
    val r = maxOf(size.width, size.height) * radiusFraction
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = Offset(size.width * centerX, size.height * centerY),
            radius = r
        )
    )
}

/** Dark gradient over a full-bleed photo so overlaid type stays readable (see [SonareCinema.scrimBrush]). */
fun Modifier.sonarePhotoScrim(): Modifier = drawBehind {
    drawRect(brush = SonareCinema.scrimBrush())
}

/**
 * Hero wash: the accent-deep top of [SonareColor.Top] fading into the canvas, with a glow at the upper
 * left. Put it behind a hero cover or a hub header in place of a flat fill.
 */
fun Modifier.sonareHeroWash(): Modifier =
    this
        .background(
            Brush.verticalGradient(
                0f to SonareColor.Top,
                0.6f to SonareColor.Canvas,
                1f to SonareColor.Canvas
            )
        )
        .sonareGlow(color = SonareColor.AccentDeep, alpha = 0.40f, centerX = 0.15f, centerY = 0.0f)


/**
 * Breathing glow: like [sonareGlow], but [alphaProvider] is read at draw time, so animating it redraws
 * only this layer and never recomposes the screen. Drive it with a guarded infinite transition.
 */
fun Modifier.sonareGlowLive(
    alphaProvider: () -> Float,
    color: Color = SonareColor.Accent,
    centerX: Float = 0.5f,
    centerY: Float = 0.0f,
    radiusFraction: Float = 0.9f
): Modifier = drawBehind {
    val r = maxOf(size.width, size.height) * radiusFraction
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alphaProvider().coerceIn(0f, 1f)), Color.Transparent),
            center = Offset(size.width * centerX, size.height * centerY),
            radius = r
        )
    )
}
