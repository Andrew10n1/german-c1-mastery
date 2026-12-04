package com.example.domain.engine

import com.example.ai.AIRequest
import com.example.ai.AIProvider
import org.json.JSONArray
import org.json.JSONObject

/**
 * AI writing feedback for Schreiben tasks (item 5): a user essay is scored
 * against the C1 writing rubric dimensions by the user's own Gemini key, and the
 * recurring error labels are fed into the existing error-pattern engine so weak
 * structures recycle like quiz mistakes. No key → no call; the UI falls back to
 * the local heuristic score. Parsing uses org.json, already a project dependency.
 */
object WritingFeedbackEngine {

    const val PROMPT_VERSION = "writing-feedback-v1"

    /** The rubric dimensions that apply to written production. */
    val writingDimensions = listOf(
        "task_achievement", "coherence", "lexical_range", "grammar"
    )

    /** Anchored CEFR descriptors used to interpret each dimension score. */
    val cefrDescriptors: Map<String, Map<String, String>> = mapOf(
        "task_achievement" to mapOf(
            "B2" to "Adequate treatment of the task; main points present but some irrelevant detail.",
            "C1" to "Fully addresses the task; relevant selection of detail; clear position.",
            "C2" to "Exemplary task fulfilment; subtle selection and consistent stance."
        ),
        "coherence" to mapOf(
            "B2" to "Generally clear organisation with some lapses in cohesion.",
            "C1" to "Well-organised, logical progression with effective cohesive devices.",
            "C2" to "Seamless coherence; sophisticated discourse signalling."
        ),
        "lexical_range" to mapOf(
            "B2" to "Sufficient vocabulary with some circumlocution and occasional collocation slips.",
            "C1" to "Wide, precise lexical range with idiomatic and collocationally sound usage.",
            "C2" to "Near-native lexical precision and stylistic flexibility."
        ),
        "grammar" to mapOf(
            "B2" to "Reasonable accuracy; complex structures mostly understandable.",
            "C1" to "High grammatical accuracy; frequent complex structures with few errors.",
            "C2" to "Consistent accuracy and mastery of complex structures."
        )
    )

    /** CEFR band for a numeric dimension score. */
    fun cefrBand(score: Int): String = when {
        score >= 85 -> "C2"
        score >= 60 -> "C1"
        else -> "B2"
    }

    data class DimensionScore(
        val dimension: String,
        val score: Int,
        val commentDe: String
    )

    data class WritingFeedback(
        val dimensions: List<DimensionScore>,
        val overallPercent: Int,
        val errorLabels: List<String>,
        val improvedVersion: String,
        val source: String
    )

    fun buildPrompt(taskPrompt: String, essay: String): String = """
Bewerte den folgenden C1-Schreibtext eines Lernenden.

Aufgabe: $taskPrompt

Text des Lernenden:
$essay

Bewerte ausschließlich nach diesen Kriterien des C1-Assessment-Rubric ($PROMPT_VERSION):
${writingDimensions.joinToString(", ")}

CEFR-Verankerung (Score 0-100 → Band: 85-100=C2, 60-84=C1, 0-59=B2):
${writingDimensions.joinToString("\n") { dim ->
    val bands = cefrDescriptors[dim] ?: emptyMap()
    "- $dim: B2=${bands["B2"]}; C1=${bands["C1"]}; C2=${bands["C2"]}"
}}

Antworte NUR als JSON-Objekt:
{
  "dimensions": [
    {"dimension": "<name>", "score": <0-100>, "commentDe": "<konkretes Feedback, max 2 Sätze>"}
  ],
  "errorLabels": ["<maschinenlesbare Fehlerlabels, z.B. KONJUNKTION_FEHLT, KASUS_FALSCH>"],
  "improvedVersion": "<korrigierte C1-Version des Textes>"
}
Kein zusätzlicher Text. Score 100 = sicher prüfungstauglich auf C1-Niveau.
    """.trim()

    /** Calls the user's provider and parses the JSON body; throws on malformed output. */
    suspend fun evaluate(
        provider: AIProvider,
        taskPrompt: String,
        essay: String
    ): WritingFeedback {
        val response = provider.generate(
            AIRequest(
                prompt = buildPrompt(taskPrompt, essay),
                temperature = 0.2
            )
        )
        return parse(response.text)
    }

    /** Parse through the shared AI-output guard (sanitize + validate). */
    fun parse(raw: String): WritingFeedback {
        val safe = AiOutputGuard.enforce(raw)
        val root = JSONObject(safe)

        val dims = mutableListOf<DimensionScore>()
        val dimsArray: JSONArray? = root.optJSONArray("dimensions")
        dimsArray?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                dims.add(
                    DimensionScore(
                        dimension = d.optString("dimension"),
                        score = d.optInt("score", 0),
                        commentDe = d.optString("commentDe")
                    )
                )
            }
        }

        val labels = mutableListOf<String>()
        root.optJSONArray("errorLabels")?.let { arr ->
            for (i in 0 until arr.length()) labels.add(arr.optString(i))
        }

        val overall = if (dims.isEmpty()) 0 else dims.map { it.score }.average().toInt()

        return WritingFeedback(
            dimensions = dims,
            overallPercent = overall,
            errorLabels = labels,
            improvedVersion = root.optString("improvedVersion"),
            source = "gemini"
        )
    }

    /**
     * Same-session rewrite re-check as a free local assessment (owner-approved
     * writing redesign, 4 Dec 2026, Instinct): wraps [localFallback] in the
     * revision-loop assessment shape. Honest wording: it says what was measured
     * (length, C1 connectors), never claims a full C1 judgement.
     */
    fun localRevisionAssessment(taskPrompt: String, essay: String): com.example.domain.model.AdaptiveProductionAssessment {
        val fb = localFallback(taskPrompt, essay)
        return com.example.domain.model.AdaptiveProductionAssessment(
            scorePercent = fb.overallPercent,
            dimensionScores = fb.dimensions.associate { it.dimension to it.score },
            feedbackDe = "Lokale Schnellprüfung deiner Überarbeitung: " +
                (fb.dimensions.firstOrNull()?.commentDe ?: "Länge und Konnektoren gemessen."),
            nextStepDe = "Vergleiche mit der KI-Rückmeldung aus der ersten Runde und arbeite die markierten Fehler noch einmal nach.",
            confidence = 0.3f,
            evaluatorVersion = "local-heuristic"
        )
    }

    /** Deterministic offline fallback: length + connector diversity heuristic. */
    fun localFallback(taskPrompt: String, essay: String): WritingFeedback {
        val words = essay.split(Regex("\\s+")).filter { it.isNotBlank() }
        val connectors = listOf("jedoch", "dennoch", "obwohl", "dessen", "indem", "wobei", "hingegen", "zum anderen")
        val connectorHits = connectors.count { essay.lowercase().contains(it) }
        val lengthScore = ((words.size / 2.2).toInt()).coerceIn(0, 60)
        val structureScore = (connectorHits * 10).coerceIn(0, 40)
        val total = (lengthScore + structureScore).coerceIn(0, 100)
        return WritingFeedback(
            dimensions = writingDimensions.map { dim ->
                DimensionScore(
                    dimension = dim,
                    score = total,
                    commentDe = "Lokale Heuristik (kein KI-Schlüssel): Wörter=${words.size}, C1-Konnektoren=$connectorHits."
                )
            },
            overallPercent = total,
            errorLabels = emptyList(),
            improvedVersion = "",
            source = "local-heuristic"
        )
    }
}
