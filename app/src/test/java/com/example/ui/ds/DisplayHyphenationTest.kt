package com.example.ui.ds

import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DsArticleTitle
import org.junit.Assert.assertEquals
import org.junit.Test

/** 15 Dec 2026 (owner, "wtf" on the Heute hero): display headlines never hyphenate, whole-word breaks only. */
class DisplayHyphenationTest {
    @Test
    fun displayStylesNeverHyphenate() {
        assertEquals(Hyphens.None, daylightSerif(28.sp).hyphens)
        assertEquals(Hyphens.None, daylightSerif(40.sp, italic = true).hyphens)
        assertEquals(Hyphens.None, DsArticleTitle.hyphens)
    }
}
