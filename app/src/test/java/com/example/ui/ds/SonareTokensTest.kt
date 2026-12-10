package com.example.ui.ds

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Motion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pins Sonare tokens v1 (7 Dec 2026): the token values themselves, and that the older systems alias them
 * where the values were identical (so adopting the tokens could not change a pixel). Contrast of the text
 * tokens is asserted in ThemeContrastTest. Spec: docs/design/sonare-tokens.md.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SonareTokensTest {

    @Test
    fun colourTokensKeepTheirSpecValues() {
        assertEquals(Color(0xFF080B18), SonareColor.Canvas)
        assertEquals(Color(0xFF0F1426), SonareColor.Surface1)
        assertEquals(Color(0xFF161C33), SonareColor.Surface2)
        assertEquals(Color(0xFF1D2440), SonareColor.Surface3)
        assertEquals(Color(0xFF8B7CF6), SonareColor.Accent)
        assertEquals(Color(0xFFD2A452), SonareColor.Gold)
        assertEquals(0.08f, SonareColor.Hairline.alpha, 0.01f)
        assertEquals(0.20f, SonareColor.HairlineStrong.alpha, 0.001f)
        assertEquals(0.60f, SonareColor.Scrim.alpha, 0.001f)
    }

    @Test
    fun legacySystemsAliasTheTokens() {
        assertEquals(SonareColor.Canvas, Immersive.Base)
        assertEquals(SonareColor.Accent, Immersive.Violet)
        assertEquals(SonareColor.OnAccent, Immersive.OnViolet)
        assertEquals(SonareColor.Surface1, Immersive.Surface1)
        assertEquals(SonareColor.Surface2, Immersive.Surface2)
        assertEquals(SonareColor.Hairline, Immersive.Hairline)
        assertEquals(SonareColor.Success, Immersive.Good)
        assertEquals(SonareColor.Error, Immersive.Bad)
        assertEquals(SonareColor.Top, PaletteB.BgTop)
        assertEquals(SonareColor.Gold, PaletteB.AchievementGold)
        assertEquals(SonareSpace.md, DsSpace.md)
        assertEquals(SonareSpace.xxxl, DsSpace.xxxl)
        assertEquals(SonareMotion.ENTER_MS, Motion.ENTER_MS)
        assertEquals(SonareMotion.REVEAL_MS, Motion.DRAMATIC_MS)
    }

    @Test
    fun spaceScaleIsOnTheFourDpGrid() {
        val scale = listOf(
            SonareSpace.xs, SonareSpace.sm, SonareSpace.md, SonareSpace.lg,
            SonareSpace.xl, SonareSpace.xxl, SonareSpace.xxxl, SonareSpace.huge
        )
        assertEquals(listOf(4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 32.dp, 48.dp), scale)
        for (step in scale) assertEquals(0f, step.value % 4f, 0f)
        assertEquals(20.dp, SonareSpace.screenMargin)
        assertEquals(24.dp, SonareSpace.screenMarginWide)
    }

    @Test
    fun radiiAndSizesFollowTheSpec() {
        assertEquals(listOf(8.dp, 12.dp, 16.dp, 24.dp), listOf(SonareRadius.segment, SonareRadius.control, SonareRadius.card, SonareRadius.sheet))
        assertEquals(48.dp, SonareSize.minTarget)
        assertEquals(52.dp, SonareSize.primaryButton)
        assertTrue(SonareSize.rowMin >= SonareSize.minTarget)
    }

    @Test
    fun motionTokensFollowTheSpec() {
        assertEquals(100, SonareMotion.PRESS_MS)
        assertEquals(0.98f, SonareMotion.PRESS_SCALE, 0f)
        assertEquals(160, SonareMotion.FEEDBACK_MS)
        assertEquals(240, SonareMotion.ENTER_MS)
        assertEquals(320, SonareMotion.LAYOUT_MS)
        assertEquals(400, SonareMotion.REVEAL_MS)
        assertEquals(200, SonareMotion.EXIT_MS)
        assertEquals(160, SonareMotion.PAGE_TOP_LEVEL_MS)
        assertEquals(0.08f, SonareMotion.PAGE_SLIDE_FRACTION, 0f)
        // Decelerate: the curve is ahead of linear early on and lands exactly on 1.
        assertTrue(SonareMotion.EaseEnter.transform(0.25f) > 0.25f)
        assertEquals(1f, SonareMotion.EaseEnter.transform(1f), 0.001f)
        // Accelerate: the exit curve starts slower than linear.
        assertTrue(SonareMotion.EaseExit.transform(0.25f) < 0.25f)
    }

    @Test
    fun elevationIsTonalAndOrdered() {
        fun lightness(c: Color) = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
        val levels = SonareElevationLevel.entries.map { lightness(it.color) }
        assertEquals(levels.sorted(), levels)
        assertEquals(SonareColor.Canvas, SonareElevationLevel.Canvas.color)
        assertEquals(SonareColor.Surface3, SonareElevationLevel.Overlay.color)
    }

    @Test
    fun typeRolesKeepTheirSizesAndNeverBoldTheSerif() {
        assertEquals(34.sp, SonareType.title1.fontSize)
        assertEquals(26.sp, SonareType.title2.fontSize)
        assertEquals(22.sp, SonareType.title3.fontSize)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Normal, SonareType.title1.fontWeight)
        assertTrue("captions are never below 12sp", SonareType.caption.fontSize.value >= 12f)
        assertEquals(16.sp, SonareType.uiBody.fontSize)
    }

    @Test
    fun everySkillAndHubResolvesToTheSingleAccentAndOnlyTheDotDiffers() {
        val skills = listOf(SkillAccent.Hoeren, SkillAccent.Lesen, SkillAccent.Sprechen, SkillAccent.Schreiben, SkillAccent.Pruefung)
        val hubs = listOf(
            HubAccent.Coach, HubAccent.Ueben, HubAccent.Wortschatz, HubAccent.Grammatik,
            HubAccent.Sprechen, HubAccent.Werkzeuge, HubAccent.Journal
        )
        for (a in skills + hubs) {
            assertEquals(SonareColor.AccentDeep, a.deep)
            assertEquals(SonareColor.Accent, a.bright)
            assertEquals(SonareColor.AccentText, a.glow)
        }
        val dots = listOf(SkillAccent.Hoeren, SkillAccent.Lesen, SkillAccent.Sprechen, SkillAccent.Schreiben).map { it.dot }
        assertEquals("the four skill dots must be distinct", 4, dots.toSet().size)
    }

    @Test
    fun accentDeepIsReadableAsInkOnAWhitePill() {
        fun ch(c: Float): Double = if (c <= 0.03928f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        val c = SonareColor.AccentDeep
        val l = 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
        assertTrue("AccentDeep on white is ${1.05 / (l + 0.05)}:1", 1.05 / (l + 0.05) >= 4.5)
    }
}
