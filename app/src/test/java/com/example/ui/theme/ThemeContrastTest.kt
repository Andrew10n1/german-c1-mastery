package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Computed WCAG 2.1 contrast for the Focus Stage tokens, so a palette edit that
 * quietly drops body text below AA fails the build instead of shipping.
 * Ratios: 4.5:1 for body text, 3.0:1 for large text and UI glyphs.
 */
class ThemeContrastTest {

    private val palette = darkVibePalette()

    private fun channel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, minimum: Double) {
        val actual = ratio(fg, bg)
        assertTrue(
            "$name is ${"%.2f".format(actual)}:1, below the required ${"%.1f".format(minimum)}:1",
            actual >= minimum
        )
    }

    @Test
    fun bodyTextPassesAaOnEveryBaseSurface() {
        val surfaces = mapOf(
            "canvasBg" to palette.canvasBg,
            "cardSurface" to palette.cardSurface,
            "elevatedSurface" to palette.elevatedSurface,
            "imprintStageBg" to palette.imprintStageBg,
            "imprintStageSurface" to palette.imprintStageSurface
        )
        for ((surfaceName, surface) in surfaces) {
            assertContrast("textPrimary on $surfaceName", palette.textPrimary, surface, 4.5)
            assertContrast("textSecondary on $surfaceName", palette.textSecondary, surface, 4.5)
        }
    }

    @Test
    fun accentAndStatusColorsPassAa() {
        val base = palette.cardSurface
        assertContrast("primaryAccent on cardSurface", palette.primaryAccent, base, 4.5)
        assertContrast("goldAccent on cardSurface", palette.goldAccent, base, 4.5)
        assertContrast("tertiaryAccent on cardSurface", palette.tertiaryAccent, base, 4.5)
        assertContrast("warningRed on cardSurface", palette.warningRed, base, 4.5)
        // 6 Dec 2026 (Berlin, Instinct): Antique Gold is pinned as the fixed semantic
        // highlight (streaks, mastery, achievements — Main ruling; not a selectable accent,
        // the 2 Dec accent retirement stands). These assertions keep its allowed uses AA-safe.
        assertContrast("achievementGold on cardSurface", com.example.ui.ds.PaletteB.AchievementGold, base, 4.5)
        assertContrast("achievementGold on canvasBg", com.example.ui.ds.PaletteB.AchievementGold, palette.canvasBg, 4.5)
        assertContrast("ink on achievementGold", com.example.ui.ds.PaletteB.BgBase, com.example.ui.ds.PaletteB.AchievementGold, 4.5)
        assertContrast("imprintStageText on stage", palette.imprintStageText, palette.imprintStageBg, 4.5)
        assertContrast("imprintStageSubtext on stage", palette.imprintStageSubtext, palette.imprintStageBg, 4.5)
    }

    @Test
    fun inkOnFilledButtonsPassesAa() {
        assertContrast("onPrimaryAccent on primaryAccent", palette.onPrimaryAccent, palette.primaryAccent, 4.5)
        assertContrast("onSecondaryAccent on secondaryAccent", palette.onSecondaryAccent, palette.secondaryAccent, 4.5)
    }

    @Test
    fun decorativeBorderStaysVisibleWithoutCarryingText() {
        assertContrast("borderStroke on canvasBg", palette.borderStroke, palette.canvasBg, 1.2)
    }

    /**
     * 28 Nov 2026 (completion run, worker A): every "Dein Stil" accent must
     * pass AA as text on every base surface AND with the ink
     * [contentColorOnAccent] picks for its filled pills — Zinnober
     * `#D64B45` failed both (pill ink 4.24:1, accent-as-text 4.46:1 canvas /
     * 3.99:1 card) and was revised to `#F0705F`. This test pins the fix: any
     * accent that drops below AA fails the build instead of shipping.
     * Also covers the tinted `DsPill` (accent text on accent@0.14 over card)
     * and the 0.92-alpha stage surfaces over a worst-case white photo
     * (session top bar / session header), where the accent is bare text.
     */
    @Test
    fun everyAccentStylePassesAaAsTextAndPillInk() {
        val surfaces = mapOf(
            "canvasBg" to palette.canvasBg,
            "cardSurface" to palette.cardSurface,
            "elevatedSurface" to palette.elevatedSurface,
            "imprintStageBg" to palette.imprintStageBg,
            "imprintStageSurface" to palette.imprintStageSurface
        )
        // DEFAULT carries no accent override, so its accent is the base amber.
        val styled = AccentStyle.entries.map { style ->
            style to (style.accent ?: palette.primaryAccent)
        }
        for ((style, accent) in styled) {
            assertContrast(
                "${style.id} pill ink on accent",
                contentColorOnAccent(accent), accent, 4.5
            )
            for ((surfaceName, surface) in surfaces) {
                assertContrast("${style.id} accent-as-text on $surfaceName", accent, surface, 4.5)
            }
            val tintedPillBg = accent.copy(alpha = 0.14f).compositeOver(palette.cardSurface)
            assertContrast("${style.id} tinted DsPill text", accent, tintedPillBg, 4.5)
            val topBarBg = palette.imprintStageSurface.copy(alpha = 0.92f).compositeOver(Color.White)
            assertContrast("${style.id} accent-as-text on top-bar surface over white photo", accent, topBarBg, 4.5)
        }
    }

    /**
     * Paper mode (29 Nov 2026, owner decision): the article reader's light
     * reading mode — warm Editorial Paper #EEE9DF (§10-aligned 29 Nov 2026
     * from the paper-mode staging value #F5EFE3), deep ink text #0E1513,
     * darkened print accents. Same WCAG 2.1 AA bar as the dark tokens: body
     * text 4.5:1 on every paper surface, every accent-as-text 4.5:1. Pills
     * render accent text on an accent@0.10 tint over the surface — but only
     * on canvas and card, the surfaces pills actually render on in the
     * reader (masthead on canvasBg; word sheet and drawer panel on
     * cardSurface; elevatedSurface is used only for the progress track, no
     * pill renders on it). That scoping matters: on elevated, three pill
     * tints fall below AA (amber 4.35, warm stone 4.46, green 4.44 — computed
     * from the token values in code), so the pill loop is scoped to canvas +
     * card instead of asserting a guarantee the design does not make.
     * Ratios computed from the token values in code (Python WCAG 2.1,
     * §10 table in files/experience-direction/staging/nav-design/
     * nav-design-notes.md): ink on paper 15.29:1; print amber 5.71:1;
     * warm stone 5.82:1; lowest text print amber 4.97:1 on elevated;
     * pill tints 4.72–5.20:1 on canvas/card. The photo stage keeps its dark
     * scrim, so its pairs are covered by the dark tests above plus the
     * stage check below.
     */
    @Test
    fun paperMode_bodyTextPassesAaOnEveryPaperSurface() {
        val paper = paperVibePalette()
        val surfaces = mapOf(
            "paper canvasBg" to paper.canvasBg,
            "paper cardSurface" to paper.cardSurface,
            "paper elevatedSurface" to paper.elevatedSurface
        )
        for ((surfaceName, surface) in surfaces) {
            assertContrast("paper textPrimary on $surfaceName", paper.textPrimary, surface, 4.5)
            assertContrast("paper textSecondary on $surfaceName", paper.textSecondary, surface, 4.5)
        }
    }

    @Test
    fun paperMode_accentsPassAaAsTextAndPillInk() {
        val paper = paperVibePalette()
        val accents = mapOf(
            "primaryAccent" to paper.primaryAccent,
            "secondaryAccent" to paper.secondaryAccent,
            "tertiaryAccent" to paper.tertiaryAccent,
            "goldAccent" to paper.goldAccent,
            "warningRed" to paper.warningRed
        )
        val surfaces = mapOf(
            "paper canvasBg" to paper.canvasBg,
            "paper cardSurface" to paper.cardSurface,
            "paper elevatedSurface" to paper.elevatedSurface
        )
        val pillSurfaces = mapOf(
            "paper canvasBg" to paper.canvasBg,
            "paper cardSurface" to paper.cardSurface
        )
        for ((accentName, accent) in accents) {
            for ((surfaceName, surface) in surfaces) {
                assertContrast("paper $accentName as text on $surfaceName", accent, surface, 4.5)
            }
            for ((surfaceName, surface) in pillSurfaces) {
                val tintedPillBg = accent.copy(alpha = 0.10f).compositeOver(surface)
                assertContrast("paper $accentName pill text on $surfaceName", accent, tintedPillBg, 4.5)
            }
        }
        assertContrast(
            "paper onPrimaryAccent on primaryAccent",
            paper.onPrimaryAccent, paper.primaryAccent, 4.5
        )
        assertContrast(
            "paper onSecondaryAccent on secondaryAccent",
            paper.onSecondaryAccent, paper.secondaryAccent, 4.5
        )
        assertContrast(
            "paper contentColorOnAccent on primaryAccent",
            contentColorOnAccent(paper.primaryAccent), paper.primaryAccent, 4.5
        )
    }

    @Test
    fun paperMode_stageKeepsDarkScrimPairs() {
        val paper = paperVibePalette()
        assertContrast("paper imprintStageText on stage", paper.imprintStageText, paper.imprintStageBg, 4.5)
        assertContrast("paper imprintStageSubtext on stage", paper.imprintStageSubtext, paper.imprintStageBg, 4.5)
        assertContrast("paper borderStroke visible on canvas", paper.borderStroke, paper.canvasBg, 1.2)
    }
    /**
     * Sonare tokens v1 (7 Dec 2026): the text tokens must pass AA (4.5:1) on every tonal surface, the
     * accent must pass the 3:1 non-text bar, ink on the accent fill must pass AA in both states, and
     * the semantic text colours and gold must pass AA on every surface. Documented in
     * docs/design/sonare-tokens.md; a token edit that breaks a pair fails here.
     */
    @Test
    fun sonareTokens_textAndAccentPassOnEveryTonalSurface() {
        val surfaces = mapOf(
            "canvas" to com.example.ui.ds.SonareColor.Canvas,
            "surface1" to com.example.ui.ds.SonareColor.Surface1,
            "surface2" to com.example.ui.ds.SonareColor.Surface2,
            "surface3" to com.example.ui.ds.SonareColor.Surface3
        )
        val text = mapOf(
            "textPrimary" to com.example.ui.ds.SonareColor.TextPrimary,
            "textSecondary" to com.example.ui.ds.SonareColor.TextSecondary,
            "textTertiary" to com.example.ui.ds.SonareColor.TextTertiary,
            "accentText" to com.example.ui.ds.SonareColor.AccentText,
            "successText" to com.example.ui.ds.SonareColor.SuccessText,
            "errorText" to com.example.ui.ds.SonareColor.ErrorText,
            "gold" to com.example.ui.ds.SonareColor.Gold
        )
        for ((surfaceName, surface) in surfaces) {
            for ((textName, fg) in text) {
                assertContrast("sonare $textName on $surfaceName", fg, surface, 4.5)
            }
            assertContrast("sonare accent fill on $surfaceName", com.example.ui.ds.SonareColor.Accent, surface, 3.0)
        }
        assertContrast(
            "sonare onAccent on accent",
            com.example.ui.ds.SonareColor.OnAccent, com.example.ui.ds.SonareColor.Accent, 4.5
        )
        assertContrast(
            "sonare onAccent on accentPressed",
            com.example.ui.ds.SonareColor.OnAccent, com.example.ui.ds.SonareColor.AccentPressed, 4.5
        )
        assertContrast(
            "sonare ink on gold",
            com.example.ui.ds.SonareColor.Canvas, com.example.ui.ds.SonareColor.Gold, 4.5
        )
    }

    /** The text tokens must keep their documented ordering: primary > secondary > tertiary. */
    @Test
    fun sonareTokens_textHierarchyKeepsItsOrder() {
        val s1 = com.example.ui.ds.SonareColor.Surface1
        val primary = ratio(com.example.ui.ds.SonareColor.TextPrimary, s1)
        val secondary = ratio(com.example.ui.ds.SonareColor.TextSecondary, s1)
        val tertiary = ratio(com.example.ui.ds.SonareColor.TextTertiary, s1)
        assertTrue("primary ($primary) must outrank secondary ($secondary)", primary > secondary)
        assertTrue("secondary ($secondary) must outrank tertiary ($tertiary)", secondary > tertiary)
    }
}
