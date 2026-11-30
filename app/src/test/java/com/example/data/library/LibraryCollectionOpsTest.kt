package com.example.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryCollectionOpsTest {
    @Test
    fun createTrimsAndRejectsDuplicatesIgnoringCase() {
        val one = LibraryCollectionOps.create(emptyList(), "  Politik   Wortschatz ", "a")
        assertEquals("Politik Wortschatz", one.single().name)
        assertNotNull(LibraryCollectionOps.nameError("politik wortschatz", one))
        assertEquals(one, LibraryCollectionOps.create(one, "POLITIK WORTSCHATZ", "b"))
        assertNotNull(LibraryCollectionOps.nameError("   ", one))
        assertNull(LibraryCollectionOps.nameError("Reisen", one))
    }

    @Test
    fun renameKeepsOwnNameValidAndDeleteRemoves() {
        val list = LibraryCollectionOps.create(LibraryCollectionOps.create(emptyList(), "A", "1"), "B", "2")
        assertEquals("A2", LibraryCollectionOps.rename(list, "1", "A2").first { it.id == "1" }.name)
        assertEquals(list, LibraryCollectionOps.rename(list, "1", "B"))
        assertEquals(listOf("2"), LibraryCollectionOps.delete(list, "1").map { it.id })
    }

    @Test
    fun toggleAddsAndRemovesAndPruneDropsStaleWords() {
        val base = LibraryCollectionOps.create(emptyList(), "A", "1")
        val added = LibraryCollectionOps.toggleWord(LibraryCollectionOps.toggleWord(base, "1", "w1"), "1", "w2")
        assertEquals(setOf("w1", "w2"), added.single().wordIds)
        assertEquals(setOf("w2"), LibraryCollectionOps.toggleWord(added, "1", "w1").single().wordIds)
        assertEquals(setOf("w2"), LibraryCollectionOps.prune(added, setOf("w2", "w9")).single().wordIds)
        val withSource = LibraryCollectionOps.toggleResource(base, "1", "https://x.de/a")
        assertEquals(setOf("https://x.de/a"), withSource.single().resourceUrls)
    }
}
