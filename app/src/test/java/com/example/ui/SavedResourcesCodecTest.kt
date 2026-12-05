package com.example.ui

import com.example.data.resource.GermanResourceFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedResourcesCodecTest {
    private val format = GermanResourceFormat.entries.first().name

    private fun entry(id: String, withUrl: Boolean = true) =
        """{"id":"$id","title":"T$id","source":"S","${if (withUrl) "url" else "x"}":"https://example.org/$id","format":"$format","summary":"","published":null,"access":""}"""

    @Test
    fun oneBrokenEntryDoesNotDropTheOtherBookmarks() {
        // Regression (5 Dec 2026 audit): the whole list was lost, then overwritten on the next save.
        val raw = "[" + listOf(entry("a"), entry("b", withUrl = false), entry("c")).joinToString(",") + "]"
        assertEquals(listOf("a", "c"), SavedResourcesCodec.parse(raw).map { it.id })
    }

    @Test
    fun unknownFormatEntryIsSkippedAndGarbageGivesEmpty() {
        val raw = "[" + entry("a").replace(format, "NOPE") + "," + entry("b") + "]"
        assertEquals(listOf("b"), SavedResourcesCodec.parse(raw).map { it.id })
        assertTrue(SavedResourcesCodec.parse("not json").isEmpty())
        assertTrue(SavedResourcesCodec.parse(null).isEmpty())
    }
}
