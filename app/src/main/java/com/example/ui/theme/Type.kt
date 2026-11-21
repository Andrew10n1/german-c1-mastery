package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

/**
 * Tabular monospace text style dedicated strictly to live timers, percentages & code metrics.
 */
val MonoTelemetryStyle = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.4.sp,
    fontFeatureSettings = "tnum"
)

val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.45).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.35.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp
    )
)

/**
 * Per-theme typography voice layered over the shared base. Differentiation lives
 * here (theme tokens), never in per-theme branches in screens.
 * - Porsche 911: precision instrument — mono telemetry labels, measured tracking.
 * - AMG: aggressive — bold condensed feel, tight tracking, heavy titles.
 * - EQ: future — light airy Jakarta display, generous line height.
 * - BVB: fan energy — oversized loud display type.
 */
fun typographyForVibe(style: VibeVisualStyle): Typography = when (style) {
    VibeVisualStyle.WEISSACH_GALLERY -> Typography.copy(
        titleMedium = Typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
        labelLarge = Typography.labelLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        labelMedium = Typography.labelMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            letterSpacing = 0.8.sp
        ),
        labelSmall = Typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            letterSpacing = 1.0.sp
        )
    )
    VibeVisualStyle.AFFALTERBACH_PERFORMANCE -> Typography.copy(
        displaySmall = Typography.displaySmall.copy(letterSpacing = (-1.0).sp),
        headlineLarge = Typography.headlineLarge.copy(letterSpacing = (-0.7).sp),
        headlineMedium = Typography.headlineMedium.copy(letterSpacing = (-0.5).sp),
        titleLarge = Typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleMedium = Typography.titleMedium.copy(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold
        ),
        labelLarge = Typography.labelLarge.copy(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    )
    VibeVisualStyle.EQ_AURORA -> Typography.copy(
        displaySmall = Typography.displaySmall.copy(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 38.sp,
            letterSpacing = (-0.2).sp
        ),
        headlineLarge = Typography.headlineLarge.copy(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 34.sp
        ),
        headlineMedium = Typography.headlineMedium.copy(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 30.sp
        ),
        headlineSmall = Typography.headlineSmall.copy(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold
        ),
        labelMedium = Typography.labelMedium.copy(letterSpacing = 0.8.sp),
        labelSmall = Typography.labelSmall.copy(letterSpacing = 0.9.sp)
    )
    VibeVisualStyle.SIGNAL_IDUNA -> Typography.copy(
        displaySmall = Typography.displaySmall.copy(
            fontSize = 34.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.8).sp
        ),
        headlineLarge = Typography.headlineLarge.copy(fontSize = 28.sp, letterSpacing = (-0.6).sp),
        headlineMedium = Typography.headlineMedium.copy(fontSize = 23.sp),
        titleLarge = Typography.titleLarge.copy(
            fontFamily = SpaceGroteskFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        ),
        labelLarge = Typography.labelLarge.copy(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp
        )
    )
}
