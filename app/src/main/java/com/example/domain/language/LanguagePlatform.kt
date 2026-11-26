package com.example.domain.language

import java.util.IllformedLocaleException
import java.util.Locale

@JvmInline
value class LanguageTag private constructor(val value: String) {
    companion object {
        fun parse(raw: String): LanguageTag? {
            if (raw.isBlank() || raw != raw.trim()) return null
            val locale = try {
                Locale.Builder().setLanguageTag(raw).build()
            } catch (_: IllformedLocaleException) {
                return null
            }
            val canonical = locale.toLanguageTag()
            if (locale.language.isBlank() || canonical == "und") return null
            return LanguageTag(canonical)
        }
    }
}

enum class WritingDirection {
    LEFT_TO_RIGHT,
    RIGHT_TO_LEFT
}

data class LanguageDefinition(
    val tag: LanguageTag,
    val englishName: String,
    val nativeName: String,
    val writingSystems: Set<String> = emptySet(),
    val writingDirection: WritingDirection = WritingDirection.LEFT_TO_RIGHT
) {
    init {
        require(englishName.isNotBlank()) { "English language name must not be blank." }
        require(nativeName.isNotBlank()) { "Native language name must not be blank." }
        require(writingSystems.all { ISO_15924.matches(it) }) {
            "Writing systems must use four-letter ISO 15924 script codes."
        }
    }

    private companion object {
        val ISO_15924 = Regex("[A-Z][a-z]{3}")
    }
}

enum class SkillFamily {
    RECEPTIVE,
    PRODUCTIVE,
    INTERACTIVE,
    MEDIATION,
    LANGUAGE_SYSTEM,
    STRATEGY
}

data class SkillDescriptor(
    val id: String,
    val family: SkillFamily,
    val labelKey: String,
    val requiredForCompletion: Boolean = true
) {
    init {
        require(STABLE_ID.matches(id)) { "Invalid skill id: $id" }
        require(labelKey.isNotBlank()) { "Skill label key must not be blank." }
    }

    private companion object {
        val STABLE_ID = Regex("[a-z][a-z0-9._-]{0,63}")
    }
}


enum class AssessmentMode {
    SELECTED_RESPONSE,
    SHORT_TEXT_RESPONSE,
    SPOKEN_RESPONSE,
    WRITTEN_PERFORMANCE,
    LISTENING_COMPREHENSION,
    READING_COMPREHENSION,
    INTERACTIVE_DIALOGUE,
    PRONUNCIATION
}

/** One independently scored dimension in a pack-defined placement assessment. */
data class PlacementDimensionDescriptor(
    val id: String,
    val skillId: String,
    val mode: AssessmentMode,
    val minimumItems: Int,
    val rubricId: String
) {
    init {
        require(STABLE_ID.matches(id)) { "Invalid placement dimension id: $id" }
        require(STABLE_ID.matches(skillId)) { "Invalid placement skill id: $skillId" }
        require(minimumItems > 0) { "Each placement dimension needs at least one item." }
        require(rubricId.isNotBlank()) { "A placement dimension must identify its scoring rubric." }
    }

    private companion object {
        val STABLE_ID = Regex("[a-z][a-z0-9._-]{0,63}")
    }
}

/**
 * Assessment coverage is declared by the language pack. This avoids assuming that
 * every language uses the same skills, task types, rubric or proficiency framework.
 */
data class PlacementAssessmentDescriptor(
    val id: String,
    val version: Int,
    val proficiencyFrameworkId: String,
    val targetLevelCodes: Set<String>,
    val dimensions: List<PlacementDimensionDescriptor>,
    val minimumTotalResponses: Int
) {
    init {
        require(STABLE_ID.matches(id)) { "Invalid placement assessment id: $id" }
        require(version > 0) { "Placement assessment version must be positive." }
        require(STABLE_ID.matches(proficiencyFrameworkId)) {
            "Invalid proficiency framework id: $proficiencyFrameworkId"
        }
        require(targetLevelCodes.isNotEmpty()) { "A placement assessment must declare its target levels." }
        require(targetLevelCodes.all { LEVEL_CODE.matches(it) }) {
            "Invalid target proficiency level code."
        }
        require(dimensions.isNotEmpty()) { "A placement assessment must define at least one dimension." }
        require(dimensions.map { it.id }.distinct().size == dimensions.size) {
            "Placement dimension ids must be unique within an assessment."
        }
        require(minimumTotalResponses >= dimensions.sumOf { it.minimumItems }) {
            "The total response minimum cannot be below the sum of dimension minimums."
        }
    }

    private companion object {
        val STABLE_ID = Regex("[a-z][a-z0-9._-]{0,63}")
        val LEVEL_CODE = Regex("[A-Za-z0-9][A-Za-z0-9._+-]{0,31}")
    }
}

data class ProficiencyLevel(
    val code: String,
    val displayName: String,
    val rank: Int
) {
    init {
        require(STABLE_CODE.matches(code)) { "Invalid proficiency level code: $code" }
        require(displayName.isNotBlank()) { "Proficiency level display name must not be blank." }
        require(rank >= 0) { "Proficiency level rank must not be negative." }
    }

    private companion object {
        val STABLE_CODE = Regex("[A-Za-z0-9][A-Za-z0-9._+-]{0,31}")
    }
}

data class ProficiencyFramework(
    val id: String,
    val displayName: String,
    val levels: List<ProficiencyLevel>
) {
    init {
        require(STABLE_ID.matches(id)) { "Invalid proficiency framework id: $id" }
        require(displayName.isNotBlank()) { "Framework display name must not be blank." }
        require(levels.isNotEmpty()) { "A proficiency framework must define at least one level." }
        require(levels.map { it.code }.distinct().size == levels.size) {
            "Proficiency level codes must be unique within a framework."
        }
        require(levels.map { it.rank }.distinct().size == levels.size) {
            "Proficiency level ranks must be unique within a framework."
        }
        require(levels.zipWithNext().all { (lower, higher) -> lower.rank < higher.rank }) {
            "Proficiency levels must be declared in ascending rank order."
        }
    }

    fun level(code: String): ProficiencyLevel? = levels.firstOrNull { it.code == code }

    private companion object {
        val STABLE_ID = Regex("[a-z][a-z0-9._-]{0,63}")
    }
}

data class LanguagePackManifest(
    val packId: String,
    val packVersion: Int,
    val language: LanguageDefinition,
    val proficiencyFrameworks: List<ProficiencyFramework>,
    val supportedLevelsByFramework: Map<String, Set<String>>,
    val skills: List<SkillDescriptor>,
    val placementAssessments: List<PlacementAssessmentDescriptor> = emptyList(),
    val minimumAppVersionCode: Long = 1L
) {
    init {
        require(STABLE_ID.matches(packId)) { "Invalid language pack id: $packId" }
        require(packVersion > 0) { "Pack version must be positive." }
        require(minimumAppVersionCode > 0L) { "Minimum app version code must be positive." }
        require(proficiencyFrameworks.isNotEmpty()) {
            "A language pack must declare at least one proficiency framework."
        }
        require(skills.isNotEmpty()) { "A language pack must declare at least one skill." }
        require(proficiencyFrameworks.map { it.id }.distinct().size == proficiencyFrameworks.size) {
            "Proficiency framework ids must be unique within a language pack."
        }
        val frameworkIds = proficiencyFrameworks.map { it.id }.toSet()
        require(supportedLevelsByFramework.keys == frameworkIds) {
            "Supported level declarations must exist for every framework and no others."
        }
        proficiencyFrameworks.forEach { framework ->
            val supportedCodes = supportedLevelsByFramework.getValue(framework.id)
            val declaredCodes = framework.levels.map { it.code }.toSet()
            require(supportedCodes.isNotEmpty()) {
                "A language pack must support at least one level in " + framework.id
            }
            require(declaredCodes.containsAll(supportedCodes)) {
                "A language pack references an unknown level in " + framework.id
            }
        }
        require(skills.map { it.id }.distinct().size == skills.size) {
            "Skill ids must be unique within a language pack."
        }
        require(placementAssessments.map { it.id }.distinct().size == placementAssessments.size) {
            "Placement assessment ids must be unique within a language pack."
        }
        val skillIds = skills.map { it.id }.toSet()
        placementAssessments.forEach { assessment ->
            require(assessment.proficiencyFrameworkId in frameworkIds) {
                "Placement assessment references an unknown proficiency framework."
            }
            val supportedCodes = supportedLevelsByFramework.getValue(assessment.proficiencyFrameworkId)
            require(supportedCodes.containsAll(assessment.targetLevelCodes)) {
                "Placement assessment references a level not supported by this language pack."
            }
            require(assessment.dimensions.all { it.skillId in skillIds }) {
                "Placement assessment references a skill not declared by this language pack."
            }
        }
    }

    private companion object {
        val STABLE_ID = Regex("[a-z][a-z0-9._-]{1,63}")
    }
}

class LanguagePackCatalog(manifests: Collection<LanguagePackManifest> = emptyList()) {
    private val byId: Map<String, LanguagePackManifest> = manifests.associateBy { it.packId }

    init {
        require(byId.size == manifests.size) { "Language pack ids must be unique." }
    }

    fun find(packId: String): LanguagePackManifest? = byId[packId]

    fun forLanguage(languageTag: LanguageTag): List<LanguagePackManifest> =
        byId.values.filter { it.language.tag == languageTag }.sortedBy { it.packId }

    fun all(): List<LanguagePackManifest> = byId.values.sortedBy { it.packId }

    fun withPack(manifest: LanguagePackManifest): LanguagePackCatalog {
        require(manifest.packId !in byId) { "Language pack already registered: " + manifest.packId }
        return LanguagePackCatalog(byId.values + manifest)
    }
}
