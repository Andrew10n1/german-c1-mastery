package com.example.domain.language

import com.example.domain.model.C1SkillDomain
import java.util.Locale

/**
 * Compatibility adapter describing the existing German C1 product as the
 * first pack in the language-neutral catalog. It does not yet replace the
 * German curriculum repository or the C1-specific planner.
 */
object GermanC1Pack {
    private val cefr = ProficiencyFramework(
        id = "cefr",
        displayName = "Common European Framework of Reference",
        levels = listOf(
            ProficiencyLevel("A1", "A1", 1),
            ProficiencyLevel("A2", "A2", 2),
            ProficiencyLevel("B1", "B1", 3),
            ProficiencyLevel("B2", "B2", 4),
            ProficiencyLevel("C1", "C1", 5),
            ProficiencyLevel("C2", "C2", 6)
        )
    )

    val manifest = LanguagePackManifest(
        packId = "german-c1",
        packVersion = 1,
        language = LanguageDefinition(
            tag = requireNotNull(LanguageTag.parse("de-DE")),
            englishName = "German",
            nativeName = "Deutsch",
            writingSystems = setOf("Latn"),
            writingDirection = WritingDirection.LEFT_TO_RIGHT
        ),
        proficiencyFrameworks = listOf(cefr),
        supportedLevelsByFramework = mapOf("cefr" to setOf("B2", "C1")),
        skills = C1SkillDomain.entries.map { domain ->
            val key = domain.id.lowercase(Locale.ROOT)
            SkillDescriptor(
                id = key,
                family = domain.toSkillFamily(),
                labelKey = "skill." + key,
                requiredForCompletion = domain != C1SkillDomain.TRANSFER &&
                    domain != C1SkillDomain.RETENTION
            )
        },
        placementAssessments = listOf(placementAssessment)
    )

    val placementAssessment = PlacementAssessmentDescriptor(
        id = "german-c1-grammar-placement",
        version = 1,
        proficiencyFrameworkId = "cefr",
        targetLevelCodes = setOf("B2", "C1"),
        minimumTotalResponses = 12,
        dimensions = listOf(
            "nominalisierung",
            "satzgefuege",
            "modalpartikeln",
            "rhetorik",
            "konjunktiv",
            "nomen-verb"
        ).mapIndexed { index, id ->
            val skillId = when (id) {
                "nominalisierung", "satzgefuege", "konjunktiv" -> "grammar"
                "modalpartikeln" -> "pragmatics"
                "rhetorik" -> "speaking"
                else -> "vocabulary"
            }
            PlacementDimensionDescriptor(
                id = "pillar." + id,
                skillId = skillId,
                mode = AssessmentMode.SELECTED_RESPONSE,
                minimumItems = 2,
                rubricId = "german-c1-grammar." + id + ".v1"
            )
        }
    )

    val catalog: LanguagePackCatalog = LanguagePackCatalog(listOf(manifest))

    private fun C1SkillDomain.toSkillFamily(): SkillFamily = when (this) {
        C1SkillDomain.LISTENING,
        C1SkillDomain.READING -> SkillFamily.RECEPTIVE

        C1SkillDomain.SPEAKING -> SkillFamily.INTERACTIVE
        C1SkillDomain.WRITING -> SkillFamily.PRODUCTIVE

        C1SkillDomain.GRAMMAR,
        C1SkillDomain.VOCABULARY,
        C1SkillDomain.PRAGMATICS -> SkillFamily.LANGUAGE_SYSTEM

        C1SkillDomain.TRANSFER,
        C1SkillDomain.RETENTION -> SkillFamily.STRATEGY
    }
}
