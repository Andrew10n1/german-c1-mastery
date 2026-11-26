package com.example

import com.example.domain.language.LanguageDefinition
import com.example.domain.language.LanguagePackCatalog
import com.example.domain.language.LanguagePackManifest
import com.example.domain.language.LanguageTag
import com.example.domain.language.ProficiencyFramework
import com.example.domain.language.PlacementAssessmentDescriptor
import com.example.domain.language.PlacementDimensionDescriptor
import com.example.domain.language.AssessmentMode
import com.example.domain.language.ProficiencyLevel
import com.example.domain.language.SkillDescriptor
import com.example.domain.language.SkillFamily
import com.example.domain.language.WritingDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePlatformTest {

    private fun framework(
        id: String = "jlpt",
        levels: List<ProficiencyLevel> = listOf(
            ProficiencyLevel("N5", "N5", 1),
            ProficiencyLevel("N4", "N4", 2),
            ProficiencyLevel("N3", "N3", 3),
            ProficiencyLevel("N2", "N2", 4),
            ProficiencyLevel("N1", "N1", 5)
        )
    ) = ProficiencyFramework(id, "Japanese-Language Proficiency Test", levels)

    private fun manifest(
        packId: String,
        tag: String,
        direction: WritingDirection = WritingDirection.LEFT_TO_RIGHT
    ): LanguagePackManifest {
        val languageTag = requireNotNull(LanguageTag.parse(tag))
        return LanguagePackManifest(
            packId = packId,
            packVersion = 1,
            language = LanguageDefinition(
                tag = languageTag,
                englishName = if (tag.startsWith("ja")) "Japanese" else "Arabic",
                nativeName = if (tag.startsWith("ja")) "日本語" else "العربية",
                writingSystems = if (tag.startsWith("ja")) setOf("Jpan") else setOf("Arab"),
                writingDirection = direction
            ),
            proficiencyFrameworks = listOf(
                ProficiencyFramework(
                    "course-progress",
                    "Course progress",
                    listOf(
                        ProficiencyLevel("foundation", "Foundation", 1),
                        ProficiencyLevel("intermediate", "Intermediate", 2),
                        ProficiencyLevel("advanced", "Advanced", 3)
                    )
                )
            ),
            supportedLevelsByFramework = mapOf(
                "course-progress" to setOf("foundation", "intermediate", "advanced")
            ),
            skills = listOf(
                SkillDescriptor("listening", SkillFamily.RECEPTIVE, "skill.listening"),
                SkillDescriptor("writing", SkillFamily.PRODUCTIVE, "skill.writing"),
                SkillDescriptor("grammar", SkillFamily.LANGUAGE_SYSTEM, "skill.grammar")
            )
        )
    }

    @Test
    fun languageTagsAreCanonicalAndMalformedTagsAreRejected() {
        assertEquals("en-US", LanguageTag.parse("EN-us")?.value)
        assertEquals("zh-Hant-TW", LanguageTag.parse("zh-hant-tw")?.value)
        assertNull(LanguageTag.parse(""))
        assertNull(LanguageTag.parse(" en-US "))
        assertNull(LanguageTag.parse("en--US"))
        assertNull(LanguageTag.parse("und"))
    }

    @Test
    fun proficiencyFrameworkDoesNotAssumeCefr() {
        val jlpt = framework()
        assertEquals(listOf("N5", "N4", "N3", "N2", "N1"), jlpt.levels.map { it.code })
        assertEquals(3, jlpt.level("N3")?.rank)
        assertNull(jlpt.level("C1"))
    }

    @Test
    fun frameworkRejectsDuplicateOrUnorderedLevels() {
        assertThrows(IllegalArgumentException::class.java) {
            framework(levels = listOf(
                ProficiencyLevel("A", "A", 1),
                ProficiencyLevel("A", "Duplicate", 2)
            ))
        }
        assertThrows(IllegalArgumentException::class.java) {
            framework(levels = listOf(
                ProficiencyLevel("N5", "N5", 2),
                ProficiencyLevel("N4", "N4", 1)
            ))
        }
    }

    @Test
    fun manifestSupportsRtlLanguagesAndPackSpecificSkills() {
        val arabic = manifest("arabic-modern-standard", "ar-EG", WritingDirection.RIGHT_TO_LEFT)
        assertEquals(WritingDirection.RIGHT_TO_LEFT, arabic.language.writingDirection)
        assertEquals(setOf("Arab"), arabic.language.writingSystems)
        assertTrue(arabic.skills.any { it.id == "grammar" && it.family == SkillFamily.LANGUAGE_SYSTEM })
    }

    @Test
    fun catalogIndexesMultiplePacksForOneLanguageWithoutMutatingOriginal() {
        val japanese = manifest("japanese-general", "ja-JP")
        val arabic = manifest("arabic-modern-standard", "ar-EG", WritingDirection.RIGHT_TO_LEFT)
        val original = LanguagePackCatalog(listOf(japanese))
        val expanded = original.withPack(arabic)

        assertEquals(listOf("japanese-general"), original.all().map { it.packId })
        assertEquals(
            listOf("arabic-modern-standard", "japanese-general"),
            expanded.all().map { it.packId }
        )
        assertEquals(
            listOf("japanese-general"),
            expanded.forLanguage(requireNotNull(LanguageTag.parse("ja-JP"))).map { it.packId }
        )
        assertFalse(expanded.forLanguage(requireNotNull(LanguageTag.parse("fr-FR"))).isNotEmpty())
    }

    @Test
    fun manifestRejectsUnknownOrMissingSupportedLevels() {
        val first = manifest("japanese-level-scope", "ja-JP")
        assertThrows(IllegalArgumentException::class.java) {
            LanguagePackManifest(
                packId = "japanese-unknown-level",
                packVersion = 1,
                language = first.language,
                proficiencyFrameworks = first.proficiencyFrameworks,
                supportedLevelsByFramework = mapOf("course-progress" to setOf("C1")),
                skills = first.skills
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            LanguagePackManifest(
                packId = "japanese-missing-framework",
                packVersion = 1,
                language = first.language,
                proficiencyFrameworks = first.proficiencyFrameworks,
                supportedLevelsByFramework = emptyMap(),
                skills = first.skills
            )
        }
    }


    @Test
    fun placementAssessmentIsPackDeclaredAndBoundToSupportedSkillsAndLevels() {
        val assessment = requireNotNull(
            com.example.domain.language.GermanC1Pack.manifest.placementAssessments.singleOrNull()
        )
        assertEquals("cefr", assessment.proficiencyFrameworkId)
        assertEquals(setOf("B2", "C1"), assessment.targetLevelCodes)
        assertEquals(12, assessment.minimumTotalResponses)
        assertEquals(6, assessment.dimensions.size)
        assertTrue(assessment.dimensions.all { it.minimumItems == 2 })
        assertTrue(assessment.dimensions.all { it.mode == AssessmentMode.SELECTED_RESPONSE })
    }

    @Test
    fun manifestRejectsPlacementAssessmentWithUnknownSkill() {
        val base = manifest("japanese-assessment", "ja-JP")
        val invalidAssessment = PlacementAssessmentDescriptor(
            id = "invalid-placement",
            version = 1,
            proficiencyFrameworkId = "course-progress",
            targetLevelCodes = setOf("foundation"),
            dimensions = listOf(
                PlacementDimensionDescriptor(
                    id = "speaking",
                    skillId = "unknown-skill",
                    mode = AssessmentMode.SPOKEN_RESPONSE,
                    minimumItems = 2,
                    rubricId = "speaking-rubric-v1"
                )
            ),
            minimumTotalResponses = 2
        )
        assertThrows(IllegalArgumentException::class.java) {
            LanguagePackManifest(
                packId = "japanese-invalid-assessment",
                packVersion = 1,
                language = base.language,
                proficiencyFrameworks = base.proficiencyFrameworks,
                supportedLevelsByFramework = base.supportedLevelsByFramework,
                skills = base.skills,
                placementAssessments = listOf(invalidAssessment)
            )
        }
    }

    @Test
    fun existingGermanC1ImplementationIsRegisteredAsAConstrainedPack() {
        val manifest = com.example.domain.language.GermanC1Pack.manifest
        assertEquals("de-DE", manifest.language.tag.value)
        assertEquals(setOf("B2", "C1"), manifest.supportedLevelsByFramework.getValue("cefr"))
        assertEquals(
            com.example.domain.model.C1SkillDomain.entries.map { it.id.lowercase(java.util.Locale.ROOT) }.toSet(),
            manifest.skills.map { it.id }.toSet()
        )
        assertEquals("german-c1", com.example.domain.language.GermanC1Pack.catalog.find("german-c1")?.packId)
    }

    @Test
    fun catalogRejectsDuplicatePackIdsAndManifestRejectsDuplicateSkillIds() {
        val first = manifest("japanese-general", "ja-JP")
        assertThrows(IllegalArgumentException::class.java) {
            LanguagePackCatalog(listOf(first, first))
        }
        assertThrows(IllegalArgumentException::class.java) {
            LanguagePackManifest(
                packId = "japanese-duplicate",
                packVersion = 1,
                language = first.language,
                proficiencyFrameworks = first.proficiencyFrameworks,
                supportedLevelsByFramework = mapOf("course-progress" to setOf("foundation")),
                skills = listOf(
                    SkillDescriptor("reading", SkillFamily.RECEPTIVE, "skill.reading"),
                    SkillDescriptor("reading", SkillFamily.RECEPTIVE, "skill.reading")
                )
            )
        }
    }
}
