package com.example

import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.Register
import com.example.data.resource.Sprachstil
import com.example.domain.engine.inRegister
import com.example.domain.engine.prioritizePersonalizedExercises
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Personalisation consumers, Tagesplan mix (3 Dec 2026, Instinct, lane L).
class PersonalisationConsumersTest {

    private fun exercise(
        id: String,
        context: String = "EVERYDAY_UMGANGSSPRACHE",
        tags: Set<String> = emptySet(),
        germanInputInformell: String = "",
        speakingTaskInformell: String = ""
    ) = PersonalizedExercise(
        id = id,
        scenarioFamilyId = "fam_$id",
        title = "Titel $id",
        skill = "NATURAL_LISTENING",
        subskill = "sub",
        context = context,
        subRegister = "Standard",
        difficulty = "C1.1",
        visualSceneType = VisualSceneType.fromRaw("WAVEFORM_RADAR"),
        learningObjective = "Ziel",
        germanInput = "Standard-Eingabe",
        audioRequirements = AudioDeliverySpec("Stil", 1, "Standard", "synthetisch", ""),
        speakers = emptyList(),
        transcriptTurns = emptyList(),
        transcript = "",
        connectedSpeechReductions = emptyList(),
        vocabulary = emptyList(),
        usefulExpressions = emptyList(),
        grammarPatterns = emptyList(),
        comprehensionTasks = emptyList(),
        speakingTask = "Standard-Aufgabe",
        interactionTask = "",
        expectedResponseCharacteristics = emptyList(),
        understandableBaseline = UnderstandableBaseline("", ""),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "",
        transferTask = "Standard-Transfer",
        delayedRetrievalTarget = "",
        reviewSchedule = "",
        tags = tags,
        germanInputInformell = germanInputInformell,
        speakingTaskInformell = speakingTaskInformell
    )

    private fun libraryOf(exercises: List<PersonalizedExercise>) = PersonalizedLibraryBundle(
        contentAudit = ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
        validationReport = BatchValidationReport(
            "test", exercises.size, 0, emptyMap(), emptyMap(), emptyMap(), 0, emptyList(), emptyList(), "ok"
        ),
        scenarioFamilies = emptyList(),
        exercises = exercises
    )

    private fun prioritizedIds(library: PersonalizedLibraryBundle, profile: PersonalisationProfile) =
        prioritizePersonalizedExercises(
            library = library,
            progressMap = emptyMap(),
            pillarSnapMap = emptyMap(),
            translationRiskDetected = false,
            selectedTrack = com.example.domain.model.ContextTrack.GENERAL,
            unresolvedMistakes = emptyList(),
            profile = profile
        ).map { it.exercise.id }

    @Test fun emptyProfileKeepsBaselineOrder() {
        val library = libraryOf(listOf(
            exercise("general"),
            exercise("engineering", context = "AUTOMOTIVE_ENGINEERING")
        ))
        val baseline = prioritizedIds(library, PersonalisationProfile())
        val withDefault = prioritizePersonalizedExercises(
            library, emptyMap(), emptyMap(), false,
            com.example.domain.model.ContextTrack.GENERAL, emptyList()
        ).map { it.exercise.id }
        assertEquals(baseline, withDefault)
    }

    @Test fun selectedFieldBoostsItsTrack() {
        val library = libraryOf(listOf(
            exercise("general"),
            exercise("engineering", context = "AUTOMOTIVE_ENGINEERING")
        ))
        val profile = PersonalisationProfile(fields = mapOf("ENGINEERING_AUTOMOTIVE" to 100))
        assertEquals(listOf("engineering", "general"), prioritizedIds(library, profile))
    }

    @Test fun fieldBankTagsBoostTaggedExercise() {
        val library = libraryOf(listOf(
            exercise("untagged"),
            exercise("tagged", tags = setOf("MEDICINE", "Wissenschaft"))
        ))
        val profile = PersonalisationProfile(fields = mapOf("MEDICINE" to 100))
        assertEquals(listOf("tagged", "untagged"), prioritizedIds(library, profile))
    }

    @Test fun informellSlotSwapsOnlyAuthoredVariants() {
        val ex = exercise(
            "mix",
            germanInputInformell = "Lockerer Eingabetext",
            speakingTaskInformell = ""
        ).inRegister(Register.INFORMELL)
        assertEquals("Lockerer Eingabetext", ex.germanInput)
        assertEquals("Standard-Aufgabe", ex.speakingTask)
        assertEquals("Standard-Transfer", ex.transferTask)
    }

    @Test fun umgangsspracheProfileDeliversInformellFirstSlot() {
        val library = libraryOf(listOf(
            exercise("mix", germanInputInformell = "Lockerer Eingabetext")
        ))
        val profile = PersonalisationProfile(styles = mapOf(Sprachstil.UMGANGSSPRACHE to 100))
        val top = prioritizePersonalizedExercises(
            library, emptyMap(), emptyMap(), false,
            com.example.domain.model.ContextTrack.GENERAL, emptyList(),
            profile = profile
        ).first().exercise
        assertEquals("Lockerer Eingabetext", top.germanInput)
    }

    @Test fun neutralProfileKeepsStandardTexts() {
        val ex = exercise("mix", germanInputInformell = "Lockerer Eingabetext")
            .inRegister(Register.NEUTRAL)
        assertEquals("Standard-Eingabe", ex.germanInput)
    }

    @Test fun profilelessVariantsStayStandardInMix() {
        val library = libraryOf(listOf(
            exercise("mix", germanInputInformell = "Lockerer Eingabetext")
        ))
        val top = prioritizePersonalizedExercises(
            library, emptyMap(), emptyMap(), false,
            com.example.domain.model.ContextTrack.GENERAL, emptyList()
        ).first().exercise
        assertEquals("Standard-Eingabe", top.germanInput)
        assertTrue(top.tags.isEmpty())
    }
}
