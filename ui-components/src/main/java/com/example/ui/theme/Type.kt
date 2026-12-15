package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.example.ui.ds.InterDaylightFamily
import com.example.uicomponents.R

/**
 * Static Regular file only (fc-query: weight 80, no fvar). Declaring Medium/SemiBold/Bold entries that
 * pointed at the same file made hierarchy lie (A6, 7 Dec 2026): only the real cut is declared; callers
 * that use it must pass `fontSynthesis = FontSynthesis.None` to avoid faux bold.
 */
val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal)
)

/** Static Regular only; see [SpaceGroteskFamily]. Material typography now runs on Inter. */
val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

/** Static Regular only; see [SpaceGroteskFamily]. */
val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

/**
 * Editorial serif (Spectral) — the Focus Stage display face: every screen
 * headline and the reading body sit on the serif; app chrome stays sans.
 * The owner picked Spectral over Playfair Display and Lora in the Nov 22
 * render comparison. The family ships 400/500/600; Bold resolves to the
 * SemiBold cut.
 */
val SpectralReadingFamily = FontFamily(
    Font(R.font.spectral_regular, FontWeight.Normal),
    Font(R.font.spectral_medium, FontWeight.Medium),
    Font(R.font.spectral_semibold, FontWeight.SemiBold)
)

/** Article headline on editorial surfaces (reading mode, magazine cards). */
val DsArticleTitle = TextStyle(
    fontFamily = SpectralReadingFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.1).sp,
    // 15 Dec 2026 (owner): headlines never hyphenate; whole-word breaks only.
    hyphens = Hyphens.None,
    lineBreak = LineBreak.Heading
)

/** Long-form reading body - magazine grade: serif, generous line height. */
val DsReadingBody = TextStyle(
    fontFamily = SpectralReadingFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 17.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.1.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph
)

/** Small reading body (28 Nov 2026): drill context / option text in SpeakHome, 14.sp/22.sp. */
val DsReadingBodySmall = TextStyle(
    fontFamily = SpectralReadingFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.1.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph
)

/** Compact reading body (28 Nov 2026): card summary body in Explore / VisualSessionBeat, 15.sp/24.sp. */
val DsReadingBodyCompact = TextStyle(
    fontFamily = SpectralReadingFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.1.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph
)

/**
 * Tabular monospace text style dedicated strictly to live timers, percentages & code metrics.
 */
val MonoTelemetryStyle = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    // JetBrains Mono ships a Regular cut only: no faux bold (A6).
    fontWeight = FontWeight.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.4.sp,
    fontFeatureSettings = "tnum"
)

/**
 * Material typography. UI roles (title medium/small, body, label) run on Inter, which ships real
 * Regular/Medium/SemiBold/Bold cuts (A6, 7 Dec 2026); headings stay on Spectral (400/500/600).
 * German hyphenation and line breaking are set here, centrally, not per call site.
 */
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 54.sp,
        letterSpacing = (-0.6).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    displayMedium = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    displaySmall = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    headlineLarge = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.45).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    headlineMedium = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    headlineSmall = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    titleLarge = TextStyle(
        fontFamily = SpectralReadingFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    titleMedium = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.05.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    titleSmall = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    bodyLarge = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph
    ),
    bodyMedium = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph
    ),
    bodySmall = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph
    ),
    labelLarge = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    labelMedium = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    ),
    labelSmall = TextStyle(
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.45.sp,
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Heading
    )
)
