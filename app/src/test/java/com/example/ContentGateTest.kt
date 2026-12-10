package com.example

import com.example.domain.engine.ContentGate
import com.example.domain.engine.ContentGateCandidate
import com.example.domain.engine.ContentGateDecision
import com.example.domain.engine.ContentGateModelReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ContentGateTest {
    @Test
    fun valid_candidate_requires_complete_model_review_before_pass() {
        assertTrue(ContentGate.evaluate(candidate(), null) is ContentGateDecision.NeedsReview)
        assertTrue(ContentGate.evaluate(candidate(), passingReview()) is ContentGateDecision.Pass)
    }

    @Test
    fun onlyAssessedReadingGetsTheLongPassageContextLimit() {
        val base = candidate().copy(contextSnippet = "a".repeat(7_000))
        assertFalse(ContentGate.evaluate(base, null).report.checks.getValue("length_limits"))
        assertTrue(ContentGate.evaluate(base.copy(assessedSkillId = "READING"), null).report.checks.getValue("length_limits"))
        assertFalse(ContentGate.evaluate(base.copy(assessedSkillId = "GRAMMAR"), null).report.checks.getValue("length_limits"))
        assertFalse(ContentGate.evaluate(base.copy(assessedSkillId = "READING", contextSnippet = "a".repeat(12_001)), null).report.checks.getValue("length_limits"))
        assertFalse(ContentGate.evaluate(base.copy(assessedSkillId = "READING", promptDe = "a".repeat(1_001)), null).report.checks.getValue("length_limits"))
    }

    @Test
    fun deterministic_defect_cases_are_rejected() {
        val valid = candidate()
        val defects = listOf(
            valid.copy(id = ""),
            valid.copy(promptDe = ""),
            valid.copy(contextSnippet = ""),
            valid.copy(options = valid.options.take(3)),
            valid.copy(options = listOf("", "Option B", "Option C", "Option D")),
            valid.copy(options = listOf("Option A", "Option A", "Option C", "Option D")),
            valid.copy(options = listOf(" Option A ", "option a", "Option C", "Option D")),
            valid.copy(correctIndex = -1),
            valid.copy(correctIndex = 4),
            valid.copy(difficulty = 5),
            valid.copy(explanationDe = ""),
            valid.copy(explanationEn = ""),
            valid.copy(trapNote = ""),
            valid.copy(promptDe = "x".repeat(1_001)),
            valid.copy(contextSnippet = "x".repeat(6_001)),
            valid.copy(options = listOf("x".repeat(301), "Option B", "Option C", "Option D"))
        )

        defects.forEachIndexed { index, defect ->
            val result = ContentGate.evaluate(defect, passingReview())
            assertTrue("Defect $index should fail: $result", result is ContentGateDecision.Fail)
        }
    }

    @Test
    fun model_quality_failure_and_answer_key_disagreement_are_rejected() {
        val naturalnessFailure = passingReview().copy(naturalness = false)
        assertTrue(
            ContentGate.evaluate(candidate(), naturalnessFailure) is ContentGateDecision.Fail
        )
        val wrongAnswer = passingReview().copy(bestAnswerIndex = 0)
        val result = ContentGate.evaluate(candidate(), wrongAnswer)
        assertTrue(result is ContentGateDecision.Fail)
        assertEquals(
            listOf("answer_index_consistency"),
            (result as ContentGateDecision.Fail).report.failures
        )
    }

    @Test
    fun reviewer_without_an_evaluator_version_is_not_approved() {
        val result = ContentGate.evaluate(candidate(), passingReview().copy(evaluatorVersion = ""))
        assertTrue(result is ContentGateDecision.NeedsReview)
    }

    @Test
    fun defective_item_corpus_is_rejected_and_valid_control_passes() {
        val defectFiles = listOf(
            "malformed.json",
            "missing-prompt.json",
            "blank-context.json",
            "options-not-array.json",
            "wrong-option-count.json",
            "blank-option.json",
            "duplicate-options.json",
            "normalized-duplicate-options.json",
            "wrong-answer-index.json",
            "invalid-correct-index.json",
            "invalid-difficulty.json",
            "overlong-prompt.json",
            "missing-explanation.json",
            "blank-trap-note.json"
        )
        defectFiles.forEach { filename ->
            val raw = fixture(filename)
            val accepted = runCatching {
                val json = JSONObject(raw)
                val candidate = fromJson(json)
                val reviewerIndex = if (json.has("reviewerBestAnswerIndex")) {
                    json.getInt("reviewerBestAnswerIndex")
                } else {
                    candidate.correctIndex
                }
                ContentGate.evaluate(candidate, passingReview().copy(bestAnswerIndex = reviewerIndex)) is
                    ContentGateDecision.Pass
            }.getOrDefault(false)
            assertFalse("$filename must be rejected", accepted)
        }

        val control = fromJson(JSONObject(fixture("valid-control.json")))
        assertTrue(ContentGate.evaluate(control, passingReview()) is ContentGateDecision.Pass)
    }

    @Test
    fun multiWordKonjunktivPatternsAreDetectable() {
        // "Konjunktiv I" contains a space: token-splitting could never match it.
        val text = "In der indirekten Rede steht Konjunktiv I, während Konjunktiv II die Irrealität markiert."
        val candidate = candidate().copy(
            pillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
            promptDe = "Welche FormMarkierung ist korrekt?",
            contextSnippet = text,
            options = listOf("Konjunktiv I", "Konjunktiv II", "Indikativ", "Imperativ"),
            explanationDe = "Konjunktiv I kennzeichnet die wiedergegebene Aussage; Konjunktiv II markiert Irrealität.",
            explanationEn = "Konjunctive I marks reported speech, Konjunctive II marks unreality.",
            trapNote = "Der Indikativ kann ebenfalls eine Quelle markieren, ist aber hier nicht gefordert."
        )
        val report = ContentGate.evaluate(candidate, null).report
        assertTrue(
            "C1 relevance must detect a multi-word Konjunktiv pattern: ${report.checks}",
            report.checks.getValue("c1_relevance_heuristic")
        )
    }

    @Test
    fun shortClozeOptionsAreNotRejectedAsUnnatural() {
        val candidate = candidate().copy(
            options = listOf("angesichts", "trotz", "wegen", "aufgrund"),
            promptDe = "Welche Präposition verlangt den Genitiv?",
            contextSnippet = "Angesichts der neuen Lage ist eine Entscheidung nötig.",
            explanationDe = "Angesichts verlangt den Genitiv.",
            explanationEn = "Angesichts requires the genitive.",
            trapNote = "Wegen wird umgangssprachlich auch mit Dativ gebraucht."
        )
        val report = ContentGate.evaluate(candidate, null).report
        assertTrue("Short options must pass basic naturalness: ${report.checks}", report.checks.getValue("basic_naturalness"))
    }

    private fun candidate() = ContentGateCandidate(
        id = "gate-control",
        promptDe = "Welcher Nebensatz lässt sich stilistisch am besten durch eine Nominalisierung mit Genitivattribut ersetzen, ohne die Aussage zu verändern?",
        contextSnippet = "Weil die Energiekosten seit Monaten steigen, muss der Vorstand trotz laufender Sparprogramme nun reagieren.",
        options = listOf(
            "Wegen die steigenden Kosten, muss der Vorstand nun handeln.",
            "Aufgrund des seit Monaten steigenden Kostendrucks sieht sich der Vorstand zum Handeln gezwungen, wie aus internen Kreisen verlautet.",
            "Die Kosten steigen seit Monaten, deshalb muss der Vorstand nun reagieren.",
            "Trotz des steigenden Kostendrucks der Vorstand bleibt untätig, was kritisiert wird."
        ),
        correctIndex = 1,
        difficulty = 3,
        explanationDe = "Die Nominalisierung 'des steigenden Kostendrucks' mit Genitivattribut verdichtet den Kausalsatz bildungssprachlich; Option A scheitert am Kasus, Option D an der Verbstellung.",
        explanationEn = "The nominalization with a genitive attribute compresses the causal clause into C1 register; options A and D fail on case and verb position respectively.",
        trapNote = "Akkusativ nach 'wegen' ist ein hartnäckiger Interferenzfehler aus der Alltagssprache; auf C1-Niveau gilt der Genitiv."
    )

    private fun passingReview() = ContentGateModelReview(
        grammarCorrect = true,
        idiomaticGerman = true,
        naturalness = true,
        registerAppropriate = true,
        c1Relevant = true,
        plausibleDistractors = true,
        explanationQuality = true,
        bestAnswerIndex = 1,
        evaluatorVersion = "fixture-review-v1"
    )

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResourceAsStream("defective_items/$name")) {
            "Missing defect-corpus fixture: $name"
        }.bufferedReader().use { it.readText() }

    private fun fromJson(json: JSONObject): ContentGateCandidate {
        val prompt = json.getString("promptDe").let { value ->
            if (value == "__REPEAT_X_1001__") "x".repeat(1_001) else value
        }
        val optionsJson = json.getJSONArray("options")
        val options = (0 until optionsJson.length()).map(optionsJson::getString)
        return ContentGateCandidate(
            id = json.getString("id"),
            promptDe = prompt,
            contextSnippet = json.getString("contextSnippet"),
            options = options,
            correctIndex = json.getInt("correctIndex"),
            difficulty = json.getInt("difficulty"),
            explanationDe = json.getString("explanationDe"),
            explanationEn = json.getString("explanationEn"),
            trapNote = json.getString("trapNote")
        )
    }
}
