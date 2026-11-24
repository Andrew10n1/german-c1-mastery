package com.example

import com.example.ui.components.SourceGenre
import com.example.ui.components.sourceGenreFor
import com.example.ui.components.sourceGenreSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceGenreVisualTest {
    @Test fun newsSourcesGetFiveWGrid() {
        assertEquals(SourceGenre.FIVE_W_GRID, sourceGenreFor("Tagesschau", null))
        assertEquals(SourceGenre.FIVE_W_GRID, sourceGenreFor(null, "https://www.zdfheute.de/politik"))
    }

    @Test fun opinionScienceAndColloquialSourcesMapToTheirGenre() {
        assertEquals(SourceGenre.ARGUMENT_MAP, sourceGenreFor("Deutschlandfunk Kommentar"))
        assertEquals(SourceGenre.CAUSE_CHAIN, sourceGenreFor("Quarks Daily"))
        assertEquals(SourceGenre.COLLOQUIAL_CHUNKS, sourceGenreFor("Deutschland3000"))
    }

    @Test fun unknownSourceGetsNoGraphic() {
        assertNull(sourceGenreFor("Irgendein Blog", "https://example.org"))
        assertNull(sourceGenreFor(null, null))
    }

    @Test fun everyGenreHasNodesAndConnectors() {
        SourceGenre.entries.forEach {
            val spec = sourceGenreSpec(it)
            assertTrue(spec.nodes.size >= 3)
            assertTrue(spec.connectors.isNotEmpty())
        }
    }
}
