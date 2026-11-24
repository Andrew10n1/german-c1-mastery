package com.example

import com.example.domain.engine.SourceInsightExtractor
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceInsightExtractorTest {

    private fun prompt(context: String, objective: String = "Zentrale Aussage erschließen.") =
        AdaptiveProductionPrompt(
            promptId = "p1", promptIndex = 0, skill = C1SkillDomain.READING,
            titleDe = "Verstehen", contextDe = context, instructionDe = "Lies den Text.",
            targetObjectiveDe = objective,
            sourceResourceTitle = "Ein Kommentar aus Deutschlandfunk",
            sourceResourceId = "dlf_kommentar"
        )

    @Test fun `no source context yields no visual`() {
        assertNull(SourceInsightExtractor.from(prompt("")))
    }

    @Test fun `source role is extracted and honestly labelled`() {
        val insight = SourceInsightExtractor.from(
            prompt("Quelle: Deutschlandfunk. Rolle dieser Quelle: Analytische Argumentation und Debatte. Den Text öffnest du in der Lesansicht.")
        )
        assertNotNull(insight)
        val role = insight!!.nodes.first { it.labelDe == "ROLLE DER QUELLE" }
        assertEquals("Analytische Argumentation und Debatte", role.text)
        assertEquals("Aus der Quellenangabe", role.provenanceDe)
        assertEquals("Ein Kommentar aus Deutschlandfunk", insight.titleDe)
    }

    @Test fun `body first sentence is quoted verbatim with provenance`() {
        val insight = SourceInsightExtractor.from(
            prompt("Rolle dieser Quelle: Debatte.", "Zentrale Aussage benennen."),
            bodyText = "Die Zeit vergeht subjektiv schneller, wenn sich der Alltag wiederholt. Dafür spricht die Forschung."
        )
        val sourceNode = insight!!.nodes.first { it.labelDe == "AUS DEM QUELLENTEXT" }
        assertEquals("Die Zeit vergeht subjektiv schneller, wenn sich der Alltag wiederholt.", sourceNode.text)
        assertTrue(sourceNode.provenanceDe.contains("wörtlich"))
        assertTrue(insight.nodes.any { it.labelDe == "LERNZIEL" })
    }

    @Test fun `short body fragment is not presented as a sentence`() {
        val insight = SourceInsightExtractor.from(prompt("Rolle dieser Quelle: Debatte."), bodyText = "Kurz.")
        assertTrue(insight!!.nodes.none { it.labelDe == "AUS DEM QUELLENTEXT" })
    }
}
