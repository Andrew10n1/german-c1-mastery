package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalVibePalette = staticCompositionLocalOf { appVibePalette() }

/* AppShapes removed (verification worker, 28 Nov 2026): it defined a second,
 * unused radius scale (12/18/24/30dp) while MaterialTheme actually uses
 * shapesForVibe() from VibeVisualStyle (8/12/16/22dp). Repo-wide search finds
 * no reference to AppShapes outside its own definition, so deleting it changes
 * no rendered shape; it removes the misleading duplicate token. */

private fun shapesForVibe(style: VibeVisualStyle) = Shapes(
    small = RoundedCornerShape(style.smallRadiusDp.dp),
    medium = RoundedCornerShape(style.mediumRadiusDp.dp),
    large = RoundedCornerShape(style.largeRadiusDp.dp),
    extraLarge = RoundedCornerShape(style.heroRadiusDp.dp)
)

@Composable
private fun animateThemeColor(target: Color, label: String, reducedMotion: Boolean): Color {
    val animated by animateColorAsState(
        targetValue = target,
        // Reduced motion (29 Nov 2026, lane E): under reduced motion an
        // accent-style swap jumps to the new colours instead of cross-fading
        // over Motion.DRAMATIC_MS (400 ms, the Motion maximum).
        animationSpec = tween(
            durationMillis = reducedDuration(reducedMotion, Motion.DRAMATIC_MS),
            easing = FastOutSlowInEasing
        ),
        label = label
    )
    return animated
}

@Composable
fun GermanC1Theme(
    content: @Composable () -> Unit
) {
    // Dark-only (P2-6, 29 Nov 2026): the former darkTheme flag was dead —
    // appVibePalette ignored it and always returned the dark palette — so
    // the parameter is removed instead of pretending to be a choice.
    val target = appVibePalette()

    // Reduced motion (29 Nov 2026, lane E): read before the animated palette
    // is built, so the colour animation can collapse to 0 ms. It cannot be
    // read from LocalReducedMotion here — this function is what provides it.
    val reducedMotion = rememberReducedMotion()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !target.isDark
                controller.isAppearanceLightNavigationBars = !target.isDark
            }
        }
    }

    val animatedPalette = VibePalette(
        visualStyle = target.visualStyle,
        isDark = target.isDark,
        canvasBg = animateThemeColor(target.canvasBg, "canvasBg", reducedMotion.value),
        cardSurface = animateThemeColor(target.cardSurface, "cardSurface", reducedMotion.value),
        elevatedSurface = animateThemeColor(target.elevatedSurface, "elevatedSurface", reducedMotion.value),
        imprintStageBg = animateThemeColor(target.imprintStageBg, "imprintStageBg", reducedMotion.value),
        imprintStageSurface = animateThemeColor(target.imprintStageSurface, "imprintStageSurface", reducedMotion.value),
        imprintStageText = animateThemeColor(target.imprintStageText, "imprintStageText", reducedMotion.value),
        imprintStageSubtext = animateThemeColor(target.imprintStageSubtext, "imprintStageSubtext", reducedMotion.value),
        borderStroke = animateThemeColor(target.borderStroke, "borderStroke", reducedMotion.value),
        primaryAccent = animateThemeColor(target.primaryAccent, "primaryAccent", reducedMotion.value),
        onPrimaryAccent = animateThemeColor(target.onPrimaryAccent, "onPrimaryAccent", reducedMotion.value),
        secondaryAccent = animateThemeColor(target.secondaryAccent, "secondaryAccent", reducedMotion.value),
        onSecondaryAccent = animateThemeColor(target.onSecondaryAccent, "onSecondaryAccent", reducedMotion.value),
        tertiaryAccent = animateThemeColor(target.tertiaryAccent, "tertiaryAccent", reducedMotion.value),
        goldAccent = animateThemeColor(target.goldAccent, "goldAccent", reducedMotion.value),
        warningRed = animateThemeColor(target.warningRed, "warningRed", reducedMotion.value),
        textPrimary = animateThemeColor(target.textPrimary, "textPrimary", reducedMotion.value),
        textSecondary = animateThemeColor(target.textSecondary, "textSecondary", reducedMotion.value),
        heroTintTop = animateThemeColor(target.heroTintTop, "heroTintTop", reducedMotion.value),
        heroTintBottom = animateThemeColor(target.heroTintBottom, "heroTintBottom", reducedMotion.value),
        heroSecondaryAccent = animateThemeColor(target.heroSecondaryAccent, "heroSecondaryAccent", reducedMotion.value),
        heroDrawableRes = target.heroDrawableRes,
        ambientGlow = animateThemeColor(target.ambientGlow, "ambientGlow", reducedMotion.value),
        surfaceBorderRim = animateThemeColor(target.surfaceBorderRim, "surfaceBorderRim", reducedMotion.value),
        dockSurface = animateThemeColor(target.dockSurface, "dockSurface", reducedMotion.value)
    )

    val colorScheme = darkColorScheme(
            primary = animatedPalette.primaryAccent,
            onPrimary = animatedPalette.onPrimaryAccent,
            primaryContainer = animatedPalette.primaryAccent.copy(alpha = 0.22f),
            onPrimaryContainer = animatedPalette.primaryAccent,
            secondary = animatedPalette.secondaryAccent,
            onSecondary = animatedPalette.onSecondaryAccent,
            secondaryContainer = animatedPalette.secondaryAccent.copy(alpha = 0.18f),
            onSecondaryContainer = animatedPalette.textPrimary,
            tertiary = animatedPalette.tertiaryAccent,
            onTertiary = contentColorOnAccent(animatedPalette.tertiaryAccent),
            tertiaryContainer = animatedPalette.tertiaryAccent.copy(alpha = 0.20f),
            onTertiaryContainer = animatedPalette.textPrimary,
            error = animatedPalette.warningRed,
            onError = Color.White,
            errorContainer = animatedPalette.warningRed.copy(alpha = 0.18f),
            onErrorContainer = animatedPalette.textPrimary,
            background = animatedPalette.canvasBg,
            onBackground = animatedPalette.textPrimary,
            surface = animatedPalette.cardSurface,
            onSurface = animatedPalette.textPrimary,
            surfaceVariant = animatedPalette.elevatedSurface,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.borderStroke
        )

    CompositionLocalProvider(
        LocalVibePalette provides animatedPalette,
        LocalReducedMotion provides reducedMotion.value
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapesForVibe(target.visualStyle),
            content = content
        )
    }
}
