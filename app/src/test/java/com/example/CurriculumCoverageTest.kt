package com.example

import com.example.domain.engine.CurriculumCoverageAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Curriculum map (spec items 12–13): every unit linked to C1 grammar topics,
 * language functions and an authored can-do ability; syllabus coverage complete
 * or with explicit gaps. The map is authored content — this test keeps it honest
 * against the bundle and forces gap updates to be made on purpose.
 */
class CurriculumCoverageTest {
    private val mapJson: String by lazy {
        val f = listOf("src/main/assets/c1_curriculum_map.json", "app/src/main/assets/c1_curriculum_map.json")
            .map(::File).first { it.exists() }
        f.readText()
    }

    /** Unit ids only, via a text scan; the full bundle parse lives in UnitSessionContentIntegrityTest. */
    private val bundleUnitIds: List<String> by lazy {
        val text = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .map(::File).first { it.exists() }.readText()
        val start = text.indexOf("\"curriculumUnits\"")
        val section = text.substring(start, text.indexOf("visualLessonDecks", start))
        Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(section).map { it.groupValues[1] }.toList()
    }

    @Test fun everyUnitIsMappedWithValidReferencesAndAnAbility() {
        val report = CurriculumCoverageAnalyzer.analyze(mapJson, bundleUnitIds)
        assertEquals("units mapped", 46, report.mappings.size)
        assertTrue("unmapped units: ${report.unmappedUnitIds}", report.unmappedUnitIds.isEmpty())
        assertTrue("orphan mappings: ${report.orphanMappingIds}", report.orphanMappingIds.isEmpty())
        assertTrue("invalid grammar refs: ${report.invalidGrammarRefs}", report.invalidGrammarRefs.isEmpty())
        assertTrue("invalid function refs: ${report.invalidFunctionRefs}", report.invalidFunctionRefs.isEmpty())
        assertTrue("units without ability: ${report.unitsWithoutAbility}", report.unitsWithoutAbility.isEmpty())
        for (m in report.mappings) {
            assertTrue("${m.unitId}: needs at least one grammar topic", m.grammarTopicIds.isNotEmpty())
            assertTrue("${m.unitId}: needs at least one function", m.functionIds.isNotEmpty())
        }
    }

    @Test fun syllabusIsFullyCoveredOrGapsAreExplicit() {
        val report = CurriculumCoverageAnalyzer.analyze(mapJson, bundleUnitIds)
        assertTrue("grammar gaps: ${report.grammarGapIds}", report.grammarGapIds.isEmpty())
        assertTrue("function gaps: ${report.functionGapIds}", report.functionGapIds.isEmpty())
        assertTrue(report.isComplete)
        // Every covering unit id really exists in the bundle.
        val ids = bundleUnitIds.toSet()
        for (item in report.grammarCoverage + report.functionCoverage) {
            assertTrue("${item.id}: covering units exist", item.coveringUnitIds.all { it in ids })
        }
    }

    @Test fun analyzerSurfacesGapsAndUnmappedUnitsOnABrokenMap() {
        // Synthetic minimal map with one unit, one grammar gap, one orphan mapping.
        val broken = """
            {"grammarSyllabus": [
                {"id": "g1", "de": "Thema eins"},
                {"id": "g2", "de": "Thema zwei, von keiner Einheit abgedeckt"}],
             "functionSyllabus": [
                {"id": "f1", "de": "Funktion eins"}],
             "units": {
                "s3-negotiate": {"grammarTopicIds": ["g1"], "functionIds": ["f1"], "ability": "Kann aushandeln."},
                "ghost-unit": {"grammarTopicIds": ["g1"], "functionIds": ["f1"], "ability": "x"},
                "no-ability": {"grammarTopicIds": ["g1"], "functionIds": ["f1"], "ability": ""}}}
        """.trimIndent()
        val report = CurriculumCoverageAnalyzer.analyze(broken, listOf("s3-negotiate", "s1-explain"))
        assertEquals(listOf("g2"), report.grammarGapIds)
        assertEquals(listOf("s1-explain"), report.unmappedUnitIds)
        // "no-ability" is not a bundle unit either, so it is an orphan as well as ability-less.
        assertEquals(listOf("ghost-unit", "no-ability"), report.orphanMappingIds)
        assertEquals(listOf("no-ability"), report.unitsWithoutAbility)
        assertFalse(report.isComplete)
        // Coverage counts mappings that reference the topic; orphans are flagged separately above.
        assertEquals(
            listOf("s3-negotiate", "ghost-unit", "no-ability"),
            report.grammarCoverage.first { it.id == "g1" }.coveringUnitIds
        )
    }

    @Test fun authoredGrammarSyllabusCoversThePublishedReferenceCanon() {
        val report = CurriculumCoverageAnalyzer.analyze(mapJson, bundleUnitIds)
        assertTrue(
            "published reference topics with no authored topic: ${report.publishedReferenceGapIds}",
            report.publishedReferenceGapIds.isEmpty()
        )
        assertTrue(
            "published reference entries with bad refs: ${report.invalidPublishedRefs}",
            report.invalidPublishedRefs.isEmpty()
        )
    }
}
