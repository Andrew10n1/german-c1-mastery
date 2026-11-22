package com.example.domain.vocabulary

import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.AuthenticListeningMission
import java.util.Locale

/**
 * Collocation and fixed-expression system (doc 1 modules 1-2, P1).
 *
 * Today collocation content lives scattered: typed entries in the repo
 * bundle's activeVocabulary (type, domain, natural example, clunky
 * equivalent) and untyped strings on listening missions
 * (keyCollocationsToCatch). This registry unifies both into one deduped,
 * frequency-orderable access point for the vocab lane, the Verfeinern beat
 * and - when its gate opens - the Umgangssprache missions.
 *
 * Nothing is invented: every entry traces to an authored source
 * (sourceId). Untyped strings stay honestly UNSPECIFIED instead of
 * guessing a grammar category.
 */
data class CollocationEntry(
    val expression: String,
    /** Authored type label, e.g. "Nomen-Verb-Verbindung"; null when the source is untyped. */
    val typeDe: String?,
    /** Authored domain label, e.g. "Beruf & Meetings"; null when unknown. */
    val domainDe: String?,
    val naturalExampleDe: String?,
    val clunkyEquivalentDe: String?,
    val sourceId: String,
    val typed: Boolean
)

object CollocationRegistry {

    fun fromSources(
        vocabCards: List<C1VocabCard>,
        missions: List<AuthenticListeningMission>
    ): List<CollocationEntry> {
        val entries = mutableListOf<CollocationEntry>()
        vocabCards.filter { it.diagramType == VisualDiagramType.COLLOCATION_NETWORK }
            .mapTo(entries) { card ->
                CollocationEntry(
                    expression = card.expression,
                    typeDe = card.grammarTag.ifBlank { null },
                    domainDe = card.register.ifBlank { null },
                    naturalExampleDe = card.exampleDe.ifBlank { null },
                    clunkyEquivalentDe = card.trapWarning
                        .substringAfter("„", "")
                        .substringBefore("“")
                        .ifBlank { null },
                    sourceId = "repo_bundle:${card.id}",
                    typed = true
                )
            }
        for (mission in missions) {
            mission.keyCollocationsToCatch.mapTo(entries) { expression ->
                CollocationEntry(
                    expression = expression,
                    typeDe = null,
                    domainDe = null,
                    naturalExampleDe = null,
                    clunkyEquivalentDe = null,
                    sourceId = "mission:${mission.id}",
                    typed = false
                )
            }
        }
        // Dedup by normalized expression; a typed entry beats an untyped one.
        return entries
            .groupBy { normalize(it.expression) }
            .values
            .map { group -> group.firstOrNull { it.typed } ?: group.first() }
            .filter { it.expression.isNotBlank() }
    }

    /** Introduction order: corpus frequency via the ranker, stable ties by expression. */
    fun orderedForIntroduction(
        entries: List<CollocationEntry>,
        ranker: VocabularyFrequencyRanker
    ): List<CollocationEntry> = ranker.orderByFrequency(entries, { it.expression }, { it.expression })

    /** Collocations anchored to one source (article/mission), for same-source beats. */
    fun forSource(entries: List<CollocationEntry>, sourceId: String): List<CollocationEntry> =
        entries.filter { it.sourceId == sourceId }

    private fun normalize(expression: String): String =
        expression.trim().lowercase(Locale.GERMANY).replace(Regex("\\s+"), " ")
}
