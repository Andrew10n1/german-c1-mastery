package com.example.ui.components.visuallearning

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PhoneticFocusWord
import com.example.domain.model.SpeakerPersona
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-logic tests for SpeakingScaffold: stage order, generic starters,
 * and the prompt / exercise / speaking-spec factories. No Compose runtime
 * is needed: the composables only render this data, and no chatbot
 * behaviour exists to test.
 */
class SpeakingScaffoldTest {

    private fun exercise() = PersonalizedExercise(
        id = "ex1", scenarioFamilyId = "fam1", title = "Gehaltsverhandlung", skill = "SPONTANEOUS_SPEAKING",
        subskill = "Argumentation", context = "GENERAL", subRegister = "Beruf",
        difficulty = "C1", visualSceneType = VisualSceneType.STEERING_COMMITTEE,
        learningObjective = "Im Gehaltsgespräch souverän argumentieren.",
        germanInput = "Ich möchte über mein Gehalt sprechen.",
        audioRequirements = AudioDeliverySpec("Dialog", 2, "Hochdeutsch", "Studio", ""),
        speakers = listOf(SpeakerPersona("Lena", "Mitarbeiterin", "sachlich", "Hochdeutsch")),
        transcriptTurns = emptyList(),
        transcript = "",
        connectedSpeechReductions = emptyList(),
        vocabulary = emptyList(),
        usefulExpressions = listOf(
            "Meiner Ansicht nach …", "Zwar …, allerdings …", "Unterm Strich …", "Darüber hinaus …"
        ),
        grammarPatterns = emptyList(),
        comprehensionTasks = emptyList(),
        speakingTask = "Bitte um ein Gehaltsgespräch und begründe deine Forderung.",
        interactionTask = "Die Leitung fragt: Was genau haben Sie in den letzten Monaten erreicht?",
        expectedResponseCharacteristics = listOf("sachlich", "belegt"),
        understandableBaseline = UnderstandableBaseline("Ich will mehr Geld.", "verständlich"),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "Nominalstil nutzen.",
        transferTask = "Verhandle eine Deadline.",
        delayedRetrievalTarget = "Unterm Strich …",
        reviewSchedule = "morgen"
    )

    @Test
    fun `stages run opening argument response closing`() {
        assertEquals(
            listOf(ConversationStage.OPENING, ConversationStage.ARGUMENT, ConversationStage.RESPONSE, ConversationStage.CLOSING),
            conversationStages()
        )
    }

    @Test
    fun `nextStage advances one stage and ends after closing`() {
        assertEquals(ConversationStage.ARGUMENT, nextStage(ConversationStage.OPENING))
        assertEquals(ConversationStage.RESPONSE, nextStage(ConversationStage.ARGUMENT))
        assertEquals(ConversationStage.CLOSING, nextStage(ConversationStage.RESPONSE))
        assertNull(nextStage(ConversationStage.CLOSING))
    }

    @Test
    fun `turn-taking alternates learner partner learner`() {
        assertTrue(ConversationStage.OPENING.isLearnerTurn)
        assertTrue(ConversationStage.ARGUMENT.isLearnerTurn)
        assertTrue(!ConversationStage.RESPONSE.isLearnerTurn)
        assertTrue(ConversationStage.CLOSING.isLearnerTurn)
    }

    @Test
    fun `every stage has generic starters and no stage invents lesson content`() {
        conversationStages().forEach { stage ->
            assertTrue("$stage must have starters", defaultStarters(stage).isNotEmpty())
            assertTrue(defaultStarters(stage).none { it.contains("Gehalt") })
        }
    }

    @Test
    fun `prompt factory builds four stages from a speaking prompt`() {
        val prompt = AdaptiveProductionPrompt(
            promptId = "auth_m_1_4", promptIndex = 4, skill = C1SkillDomain.SPEAKING,
            titleDe = "Eine eigenständige Position vertreten",
            contextDe = "Thema: Klima und Energie. Quelle: DLF.",
            instructionDe = "Beziehe eigenständig Position und begründe sie mit zwei Argumenten.",
            targetObjectiveDe = "Eine zusammenhängende C1-Stellungnahme formulieren.",
            sourceResourceTitle = "Klima und Energie"
        )
        val data = speakingScaffoldFromPrompt(prompt)
        assertEquals("Eine eigenständige Position vertreten", data.topicDe)
        assertEquals(4, data.stages.size)
        assertEquals(ConversationStage.OPENING, data.stages[0].stage)
        assertTrue(data.stages.all { it.starters.isNotEmpty() })
        assertNull(data.targetSentence)
        assertNull(data.followUpDe)
    }

    @Test
    fun `exercise factory distributes useful expressions across argument and response`() {
        val data = speakingScaffoldFromExercise(exercise())
        assertEquals("Gehaltsverhandlung", data.topicDe)
        assertEquals("Bitte um ein Gehaltsgespräch und begründe deine Forderung.", data.targetSentence)
        assertEquals(
            "Die Leitung fragt: Was genau haben Sie in den letzten Monaten erreicht?",
            data.followUpDe
        )
        val argumentPhrases = data.stages.first { it.stage == ConversationStage.ARGUMENT }.usefulPhrases
        val responsePhrases = data.stages.first { it.stage == ConversationStage.RESPONSE }.usefulPhrases
        assertEquals(3, argumentPhrases.size)
        assertEquals(listOf("Darüber hinaus …"), responsePhrases)
        assertTrue("No expression is used twice", (argumentPhrases + responsePhrases).distinct().size == 4)
    }

    @Test
    fun `speaking-spec factory keeps target sentence and phonetic focus`() {
        val spec = C1SpeakingPromptSpec(
            id = "sp1", title = "Aussprache und Register",
            targetSentence = "Ich schätze mal, das lässt sich durchaus vertreten.",
            category = "Aussprache", contextBrief = "Diskussion im Seminar.",
            difficultyLevel = "C1",
            phoneticFocusWords = listOf(
                PhoneticFocusWord("durchaus", "ˈdʊʁçʔaʊs", "Betonung", "Erste Silbe betonen.")
            ),
            audioPromptSpeed = 1.0f
        )
        val data = speakingScaffoldFromSpeakingSpec(spec)
        assertEquals("Ich schätze mal, das lässt sich durchaus vertreten.", data.targetSentence)
        assertEquals(1, data.phoneticFocus.size)
        assertEquals("durchaus", data.phoneticFocus[0].word)
        assertEquals("Diskussion im Seminar.", data.contextDe)
    }
}
