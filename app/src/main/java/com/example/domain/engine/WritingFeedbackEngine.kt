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

    /** Tolerant parse: extracts the first JSON object from the model output. */
    fun parse(raw: String): WritingFeedback {
        val start = raw.indexOf('{')
        require(start >= 0) { "no JSON object in model output" }
        val root = JSONObject(raw.substring(start))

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
