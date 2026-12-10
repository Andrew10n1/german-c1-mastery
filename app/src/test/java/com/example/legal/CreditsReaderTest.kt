package com.example.legal

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner

/**
 * Worker F (28 Nov 2026): the "Bildnachweise" entry in Profil → Rechtliches opens
 * `LegalDocumentScreen("credits")`, which reads the bundled credits file at runtime.
 * The parsing and routing below are pure and unit-tested here; the resource load
 * itself is pinned by [CreditsResourceTest] at the bottom of this file, which needs
 * the raw file named `credits.md` (see the note on [loadCreditsMarkdown]).
 */
class CreditsReaderTest {

    @Test
    fun `credits document id routes to the credits screen`() {
        assertTrue(isCreditsDocument("credits"))
        assertTrue(isCreditsDocument(CREDITS_DOCUMENT_ID))
    }

    @Test
    fun `other document ids do not route to the credits screen`() {
        assertFalse(isCreditsDocument("privacy"))
        assertFalse(isCreditsDocument("imprint"))
        assertFalse(isCreditsDocument("terms"))
        assertFalse(isCreditsDocument(""))
        assertFalse(isCreditsDocument("CREDITS"))
    }

    @Test
    fun `headings keep their level and lose the hash markers`() {
        val lines = parseCreditsMarkdown("# Credits\n## Fotos\n### Details\nBody text")
        assertEquals(
            listOf(
                CreditsLine(1, "Credits"),
                CreditsLine(2, "Fotos"),
                CreditsLine(3, "Details"),
                CreditsLine(0, "Body text")
            ),
            lines
        )
    }

    @Test
    fun `hashes without a following space are body text, not headings`() {
        val lines = parseCreditsMarkdown("##ohne Leerzeichen\n#Nope\n#### Vier Ebenen")
        assertEquals(
            listOf(
                CreditsLine(0, "##ohne Leerzeichen"),
                CreditsLine(0, "#Nope"),
                CreditsLine(0, "#### Vier Ebenen")
            ),
            lines
        )
    }

    @Test
    fun `table rows and blank lines stay body text`() {
        val lines = parseCreditsMarkdown("| A | B |\n\nSome body.")
        assertEquals(
            listOf(
                CreditsLine(0, "| A | B |"),
                CreditsLine(0, ""),
                CreditsLine(0, "Some body.")
            ),
            lines
        )
    }

    @Test
    fun `empty document parses to a single empty body line`() {
        assertEquals(listOf(CreditsLine(0, "")), parseCreditsMarkdown(""))
    }
}

/**
 * Robolectric: the bundled credits file must actually load through
 * `Resources.openRawResource(R.raw.credits)`. This only passes once the raw file
 * is named `credits.md` (lowercase); see the note on [loadCreditsMarkdown].
 */
@RunWith(SonareRobolectricTestRunner::class)
class CreditsResourceTest {

    @Test
    fun `bundled credits file loads and is non-blank`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val markdown = loadCreditsMarkdown(context.resources)
        assertNotNull(
            "R.raw.credits did not resolve — the raw file must be named credits.md",
            markdown
        )
        assertTrue(markdown!!.isNotBlank())
        assertTrue(markdown.contains("Credits"))
    }
}
