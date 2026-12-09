package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MySourceStoreTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun store() = MySourceStore(File(tmp.root, "my-sources"))
    private fun added(r: MySourceStore.AddResult) = (r as MySourceStore.AddResult.Added).source

    @Test fun roundTripKeepsEveryFieldIncludingAwkwardCharacters() {
        val s = store()
        val text = "Erster Absatz mit = Gleichzeichen und \\ Backslash.\n\nZweiter Absatz\nmit Zeilenumbruch."
        val a = added(s.add("Titel\nmit Umbruch \\ und = Zeichen", "https://www.zeit.de/a?b=c", "zeit.de", text, true, now = 1000L))
        val back = store().get(a.id)!!
        assertEquals("Titel\nmit Umbruch \\ und = Zeichen", back.title)
        assertEquals("https://www.zeit.de/a?b=c", back.url)
        assertEquals("zeit.de", back.origin)
        assertEquals(1000L, back.addedAt)
        assertTrue(back.truncated)
        assertEquals(text, back.text)
        assertFalse(back.isPasted)
    }

    @Test fun pastedItemHasNoUrlAndListIsNewestFirst() {
        val s = store()
        val a = added(s.add("A", null, "eingefügter Text", "alpha", false, now = 1L))
        val b = added(s.add("B", null, "eingefügter Text", "beta", false, now = 2L))
        assertTrue(a.isPasted)
        assertEquals(listOf(b.id, a.id), s.list().map { it.id })
    }

    @Test fun deleteRemovesOnlyThatItem() {
        val s = store()
        val a = added(s.add("A", null, "o", "alpha", false))
        val b = added(s.add("B", null, "o", "beta", false))
        assertTrue(s.delete(a.id))
        assertNull(s.get(a.id))
        assertNotNull(s.get(b.id))
        assertFalse(s.delete(a.id))
    }

    @Test fun fullListRefusesInsteadOfDroppingAnOldItem() {
        val s = store()
        repeat(MySourceStore.MAX_ITEMS) { added(s.add("T$it", null, "o", "text $it", false, now = it.toLong())) }
        assertEquals(MySourceStore.AddResult.Full, s.add("zu viel", null, "o", "x", false))
        assertEquals(MySourceStore.MAX_ITEMS, s.list().size)
        s.delete(s.list().first().id)
        assertTrue(s.add("jetzt ja", null, "o", "x", false) is MySourceStore.AddResult.Added)
    }

    @Test fun corruptAndForeignFilesAreIgnoredNotFatal() {
        val s = store()
        val a = added(s.add("A", null, "o", "alpha", false))
        val dir = File(tmp.root, "my-sources")
        File(dir, "kaputt.src").writeText("kein Header")
        File(dir, "leer.src").writeText("")
        File(dir, "fremd.txt").writeText("x")
        assertEquals(listOf(a.id), s.list().map { it.id })
    }

    @Test fun idsCannotEscapeTheFolder() {
        val s = store()
        File(tmp.root, "geheim.src").writeText("x")
        assertNull(s.get("../geheim"))
        assertFalse(s.delete("../geheim"))
        assertTrue(File(tmp.root, "geheim.src").exists())
    }

    @Test fun writeLeavesNoTempFileBehind() {
        val s = store()
        added(s.add("A", null, "o", "alpha", false))
        assertTrue(File(tmp.root, "my-sources").listFiles()!!.none { it.name.endsWith(".tmp") })
    }
}
