package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt

/**
 * Source-grounded teaching content for a source-specific visual (feature review #1).
 *
 * Every node comes from a real field that already exists on the prompt or from
 * the source's own body text — never invented. If there is no source context,
 * the extractor returns null and the caller keeps its existing fallback.
 *
 * Labels say WHERE the line came from, so a source-role description is never
 * presented as "the author's thesis".
 */
data class SourceInsightNode(
    val labelDe: String,
    val text: String,
    val provenanceDe: String
)

data class SourceInsight(
    val titleDe: String,
    val nodes: List<SourceInsightNode>
)

object SourceInsightExtractor {

    /** Requires real source context — a bare objective alone is not source grounding. */
    fun from(prompt: AdaptiveProductionPrompt, bodyText: String? = null): SourceInsight? {
        val context = prompt.contextDe.trim()
        if (context.isBlank()) return null

        val nodes = mutableListOf<SourceInsightNode>()

        // Role of the source, authored by the content team (see AuthenticArticleLessonEngine).
        val role = Regex("Rolle dieser Quelle:\\s*([^.]+)", RegexOption.IGNORE_CASE)
            .find(context)?.groupValues?.getOrNull(1)?.trim()
            ?: context.takeIf { it.length <= 220 }?.trimEnd('.', ' ')
        if (!role.isNullOrBlank()) {
            nodes += SourceInsightNode(
                labelDe = "ROLLE DER QUELLE",
                text = role,
                provenanceDe = "Aus der Quellenangabe"
            )
        }

        // The first sentence of the actual source body — verbatim, with an
        // honest label. Never paraphrased into a fabricated thesis.
        val firstSentence = bodyText?.trim()?.let { text ->
            val end = text.indexOfFirst { it == '.' || it == '!' || it == '?' || it == '\n' }
            val candidate = if (end > 40) text.take(end + 1).trim() else text.take(240).trim()
            candidate.takeIf { it.length >= 40 }
        }
        if (firstSentence != null) {
            nodes += SourceInsightNode(
                labelDe = "AUS DEM QUELLENTEXT",
                text = firstSentence,
                provenanceDe = "Erster Absatz der Quelle · wörtlich"
            )
        }

        // Learning objective authored for this source.
        prompt.targetObjectiveDe.takeIf { it.isNotBlank() }?.let {
            nodes += SourceInsightNode(
                labelDe = "LERNZIEL",
                text = it.trim(),
                provenanceDe = "Aus der Lektionsvorgabe"
            )
        }

        return if (nodes.isEmpty()) null else SourceInsight(
            titleDe = prompt.sourceResourceTitle?.takeIf { it.isNotBlank() }
                ?: prompt.titleDe,
            nodes = nodes
        )
    }
}
