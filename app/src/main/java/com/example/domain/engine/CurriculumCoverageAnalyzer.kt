package com.example.domain.engine

import org.json.JSONArray
import org.json.JSONObject

/**
 * Curriculum coverage (spec items 12–13): links every unit to C1 grammar topics,
 * language functions and an authored can-do ability, and reports coverage against
 * the syllabus with explicit gaps — never a percentage.
 *
 * The map is authored (see c1_curriculum_map.json provenance); the analyzer's job
 * is to keep it honest: no unmapped units, no orphan references, no silent gaps.
 */
object CurriculumCoverageAnalyzer {

    data class SyllabusItem(val id: String, val de: String, val coveringUnitIds: List<String>)

    data class UnitMapping(
        val unitId: String,
        val grammarTopicIds: List<String>,
        val functionIds: List<String>,
        val ability: String
    )

    data class Report(
        val grammarCoverage: List<SyllabusItem>,
        val functionCoverage: List<SyllabusItem>,
        val grammarGapIds: List<String>,
        val functionGapIds: List<String>,
        val unmappedUnitIds: List<String>,
        val orphanMappingIds: List<String>,
        val invalidGrammarRefs: Map<String, List<String>>,
        val invalidFunctionRefs: Map<String, List<String>>,
        val unitsWithoutAbility: List<String>,
        val mappings: List<UnitMapping>
    ) {
        val isComplete: Boolean
            get() = grammarGapIds.isEmpty() && functionGapIds.isEmpty() &&
                unmappedUnitIds.isEmpty() && orphanMappingIds.isEmpty() &&
                invalidGrammarRefs.isEmpty() && invalidFunctionRefs.isEmpty() &&
                unitsWithoutAbility.isEmpty()
    }

    fun analyze(mapJson: String, bundleUnitIds: List<String>): Report {
        val map = JSONObject(mapJson)
        val grammar = map.getJSONArray("grammarSyllabus")
        val functions = map.getJSONArray("functionSyllabus")
        val units = map.getJSONObject("units")

        val grammarDe = grammar.let { arr ->
            (0 until arr.length()).associate {
                arr.getJSONObject(it).let { o -> o.getString("id") to o.getString("de") }
            }
        }
        val functionDe = functions.let { arr ->
            (0 until arr.length()).associate {
                arr.getJSONObject(it).let { o -> o.getString("id") to o.getString("de") }
            }
        }

        val bundleIds = bundleUnitIds.toSet()
        val mappedIds = units.keys().asSequence().toList().toSet()

        val mappings = mappedIds.map { unitId ->
            val o = units.getJSONObject(unitId)
            UnitMapping(
                unitId = unitId,
                grammarTopicIds = o.getJSONArray("grammarTopicIds").toStringList(),
                functionIds = o.getJSONArray("functionIds").toStringList(),
                ability = o.getString("ability")
            )
        }

        fun coverage(syllabusDe: Map<String, String>, pick: (UnitMapping) -> List<String>): List<SyllabusItem> =
            syllabusDe.map { (id, de) ->
                SyllabusItem(id, de, mappings.filter { pick(it).contains(id) }.map { it.unitId })
            }

        val grammarCoverage = coverage(grammarDe) { it.grammarTopicIds }
        val functionCoverage = coverage(functionDe) { it.functionIds }

        fun invalidRefs(refs: (UnitMapping) -> List<String>, valid: Set<String>): Map<String, List<String>> =
            mappings.mapNotNull { m ->
                val bad = refs(m).filter { it !in valid }
                if (bad.isEmpty()) null else m.unitId to bad
            }.toMap()

        return Report(
            grammarCoverage = grammarCoverage,
            functionCoverage = functionCoverage,
            grammarGapIds = grammarCoverage.filter { it.coveringUnitIds.isEmpty() }.map { it.id },
            functionGapIds = functionCoverage.filter { it.coveringUnitIds.isEmpty() }.map { it.id },
            unmappedUnitIds = (bundleIds - mappedIds).sorted(),
            orphanMappingIds = (mappedIds - bundleIds).sorted(),
            invalidGrammarRefs = invalidRefs({ it.grammarTopicIds }, grammarDe.keys),
            invalidFunctionRefs = invalidRefs({ it.functionIds }, functionDe.keys),
            unitsWithoutAbility = mappings.filter { it.ability.isBlank() }.map { it.unitId },
            mappings = mappings
        )
    }

    private fun JSONArray.toStringList(): List<String> = (0 until length()).map { getString(it) }
}
