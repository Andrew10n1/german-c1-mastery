package com.example.ui.ds

import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** A6 (7 Dec 2026): Instrument Serif ships Regular/Italic only, so it must never render faux bold. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DaylightTypographyTest {

    @Test
    fun daylightSerifIsNormalWeightWithoutSynthesis() {
        listOf(false, true).forEach { italic ->
            val style = daylightSerif(30.sp, italic = italic)
            assertEquals(FontWeight.Normal, style.fontWeight)
            assertEquals(FontSynthesis.None, style.fontSynthesis)
            assertEquals(LineBreak.Heading, style.lineBreak)
        }
    }

    @Test
    fun daylightSerifStaysSyntheticBoldFreeEvenWhenACallSiteAsksForBold() {
        val style = daylightSerif(30.sp).copy(fontWeight = FontWeight.Bold)
        // Synthesis stays off, so Bold resolves to the real Regular cut instead of a smeared faux bold.
        assertEquals(FontSynthesis.None, style.fontSynthesis)
    }

    @Test
    fun instrumentSerifDeclaresOnlyRealCuts() {
        val fonts = (InstrumentSerifFamily as FontListFontFamily).fonts
        assertTrue(fonts.isNotEmpty())
        fonts.forEach { assertEquals(FontWeight.Normal, it.weight) }
    }

    @Test
    fun staticRegularFamiliesDoNotDeclareFakeWeights() {
        listOf(PlusJakartaSansFamily, SpaceGroteskFamily, JetBrainsMonoFamily).forEach { family ->
            (family as FontListFontFamily).fonts.forEach { assertEquals(FontWeight.Normal, it.weight) }
        }
    }

    @Test
    fun interDeclaresRegularMediumSemiBoldBold() {
        val weights = (InterDaylightFamily as FontListFontFamily).fonts.map { it.weight }.toSet()
        assertEquals(
            setOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold),
            weights
        )
    }

    @Test
    fun germanHyphenationAndKickerTrackingAreCentral() {
        assertEquals(0.8f, DaylightLabel.letterSpacing.value, 0.0001f)
        assertEquals(Hyphens.Auto, DaylightLabel.hyphens)
        assertEquals(Hyphens.Auto, daylightReading().hyphens)
        assertEquals(LineBreak.Paragraph, daylightReading().lineBreak)
        assertEquals(Hyphens.Auto, Typography.bodyMedium.hyphens)
        assertEquals(LineBreak.Paragraph, Typography.bodyMedium.lineBreak)
        assertEquals(LineBreak.Heading, Typography.titleLarge.lineBreak)
    }
}
