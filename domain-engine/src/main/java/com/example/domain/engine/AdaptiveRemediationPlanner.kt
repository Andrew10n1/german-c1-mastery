package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.RemediationStep
import com.example.domain.model.RemediationStepType
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.roundToInt

object AdaptiveRemediationPlanner {
    fun toPlan(task: AdaptiveLearningTaskEntity): AdaptiveRemediationPlan? {
        val skill = C1SkillDomain.fromId(task.skillId) ?: return null
        val pillar = C1Pillar.entries.firstOrNull { it.id == task.targetPillarId } ?: return null
        val intervention = AdaptiveInterventionType.entries.firstOrNull { it.name == task.interventionType } ?: return null
        return AdaptiveRemediationPlan(
            planId = task.planId,
            skill = skill,
            targetPillar = pillar,
            evidenceCount = task.evidenceCount,
            evidenceSummaryDe = task.evidenceSummaryDe,
            objectiveDe = task.objectiveDe,
            scaffoldingLevel = task.scaffoldingLevel,
            taskConstraintDe = if (task.stage == "DELAYED_TRANSFER" || task.stage == "WEEKLY_TRANSFER") task.delayedTransferTaskDe else task.taskConstraintDe,
            successCriteriaDe = task.successCriteriaDe,
            minimumScorePercent = task.minimumScorePercent,
            maxAttempts = task.maxAttempts,
            retryRuleDe = task.retryRuleDe,
            delayedTransferTaskDe = task.delayedTransferTaskDe,
            transferDelayHours = task.transferDelayHours,
            interventionType = intervention,
            remediationSteps = buildRemediationSteps(skill, pillar, intervention, task.scaffoldingLevel)
        )
    }

    private fun buildRemediationSteps(
        skill: C1SkillDomain,
        pillar: C1Pillar,
        intervention: AdaptiveInterventionType,
        scaffoldingLevel: Int
    ): List<RemediationStep> {
        return listOf(
            RemediationStep(
                stepNumber = 1,
                stepType = RemediationStepType.DIAGNOSTIC_PROBE,
                titleDe = "Diagnostischer Feinabgleich",
                descriptionDe = "Präzise 3PL-IRT Sonde identifiziert den exakten Wissensbruchpunkt.",
                estimatedMinutes = 3,
                interventionType = intervention,
                scaffoldLevel = scaffoldingLevel,
                successCriteriaDe = "Mindestens 2 von 3 Items korrekt; Antwortzeit < 8s für L2+ Items.",
                visualDiagramHint = when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> "NOMINAL_TRANSFORM_FLOW"
                    C1Pillar.KONJUNKTIV -> "KONJUNKTIV_SPECTRUM"
                    C1Pillar.SATZGEFUEGE -> "PARTICIPLE_UNPACK_TREE"
                    C1Pillar.NOMEN_VERB,
                    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
                    C1Pillar.ADJEKTIV_NOMEN,
                    C1Pillar.VERB_ADVERB -> "COLLOCATION_NETWORK"
                    C1Pillar.MODALPARTIKELN -> "MODAL_PARTICLE_MATRIX"
                    C1Pillar.RHETORIK -> "ARGUMENT_PYRAMID"
                }
            ),
            RemediationStep(
                stepNumber = 2,
                stepType = RemediationStepType.CORE_THEORY,
                titleDe = "Kern-Theorie: Visuelle Konzept-Klärung",
                descriptionDe = "Vorher→Nachher Diagramm mit Mikro-Beispiel & Falle – 80/20 Fokus auf das eine Muster.",
                estimatedMinutes = 5,
                interventionType = AdaptiveInterventionType.VISUAL_EXPLANATION,
                scaffoldLevel = scaffoldingLevel,
                successCriteriaDe = "Lerner erklärt das Muster in eigenen Worten; Checkpoint-Frage korrekt beantwortet.",
                visualDiagramHint = when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> "NOMINAL_TRANSFORM_FLOW"
                    C1Pillar.KONJUNKTIV -> "KONJUNKTIV_SPECTRUM"
                    C1Pillar.SATZGEFUEGE -> "SENTENCE_BRACKET_ARCH"
                    C1Pillar.NOMEN_VERB,
                    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
                    C1Pillar.ADJEKTIV_NOMEN,
                    C1Pillar.VERB_ADVERB -> "COLLOCATION_NETWORK"
                    C1Pillar.MODALPARTIKELN -> "MODAL_PARTICLE_MATRIX"
                    C1Pillar.RHETORIK -> "ARGUMENT_PYRAMID"
                }
            ),
            RemediationStep(
                stepNumber = 3,
                stepType = RemediationStepType.VISUAL_APPLICATION,
                titleDe = "Visuelle Anwendung: Kontrast-Paare & Clause-Snap",
                descriptionDe = "Minimalpaare nebeneinander; Lerner wählt & begründet; dann Clause-Snap Puzzle lösen.",
                estimatedMinutes = 4,
                interventionType = AdaptiveInterventionType.CONTRASTIVE_REPAIR,
                scaffoldLevel = (scaffoldingLevel - 1).coerceAtLeast(0),
                successCriteriaDe = "3 von 4 Kontrast-Paaren korrekt; Clause-Snap in < 60s gelöst.",
                visualDiagramHint = when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> "NOMINAL_TRANSFORM_FLOW"
                    C1Pillar.KONJUNKTIV -> "KONJUNKTIV_SPECTRUM"
                    C1Pillar.SATZGEFUEGE -> "PARTICIPLE_UNPACK_TREE"
                    C1Pillar.NOMEN_VERB,
                    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
                    C1Pillar.ADJEKTIV_NOMEN,
                    C1Pillar.VERB_ADVERB -> "COLLOCATION_NETWORK"
                    C1Pillar.MODALPARTIKELN -> "MODAL_PARTICLE_MATRIX"
                    C1Pillar.RHETORIK -> "ARGUMENT_PYRAMID"
                }
            ),
            RemediationStep(
                stepNumber = 4,
                stepType = RemediationStepType.SPEAKING_TRANSFER,
                titleDe = "Sprech-Transfer: Freie Produktion im Kontext",
                descriptionDe = "Spontane Äußerung (30–60s) im Track-Kontext (AMG/911, BVB, Esslingen) – Zielform 1× natürlich einbauen.",
                estimatedMinutes = 5,
                interventionType = AdaptiveInterventionType.SPONTANEOUS_PRODUCTION,
                scaffoldLevel = (scaffoldingLevel - 1).coerceAtLeast(0),
                successCriteriaDe = "Zielform idiomatisch & registertreffend verwendet; keine Lehnübersetzung; Flüssigkeit ≥ 70%.",
                visualDiagramHint = when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> "NOMINAL_TRANSFORM_FLOW"
                    C1Pillar.KONJUNKTIV -> "KONJUNKTIV_SPECTRUM"
                    C1Pillar.SATZGEFUEGE -> "SENTENCE_BRACKET_ARCH"
                    C1Pillar.NOMEN_VERB,
                    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
                    C1Pillar.ADJEKTIV_NOMEN,
                    C1Pillar.VERB_ADVERB -> "COLLOCATION_NETWORK"
                    C1Pillar.MODALPARTIKELN -> "MODAL_PARTICLE_MATRIX"
                    C1Pillar.RHETORIK -> "ARGUMENT_PYRAMID"
                }
            ),
            RemediationStep(
                stepNumber = 5,
                stepType = RemediationStepType.DELAYED_PROBE,
                titleDe = "Verzögerte Probe: 24h+ Retention & Transfer Check",
                descriptionDe = "Nach ≥ 24h: Neues Parallel-Item ohne Hinweis – misst echtes Behalten und Transfer.",
                estimatedMinutes = 2,
                interventionType = AdaptiveInterventionType.DELAYED_TRANSFER,
                scaffoldLevel = 0,
                successCriteriaDe = "Korrekt & schnell (< 7s) ohne Hinweis; beweist konsolidiertes Wissen, nicht Kurzzeitgedächtnis.",
                visualDiagramHint = when (pillar) {
                    C1Pillar.NOMINALISIERUNG -> "NOMINAL_TRANSFORM_FLOW"
                    C1Pillar.KONJUNKTIV -> "KONJUNKTIV_SPECTRUM"
                    C1Pillar.SATZGEFUEGE -> "PARTICIPLE_UNPACK_TREE"
                    C1Pillar.NOMEN_VERB,
                    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
                    C1Pillar.ADJEKTIV_NOMEN,
                    C1Pillar.VERB_ADVERB -> "COLLOCATION_NETWORK"
                    C1Pillar.MODALPARTIKELN -> "MODAL_PARTICLE_MATRIX"
                    C1Pillar.RHETORIK -> "ARGUMENT_PYRAMID"
                }
            )
        )
    }

    fun skillFor(taskType: String, pillarId: String?): C1SkillDomain? = when (taskType.uppercase()) {
        "MEDIA_COMPREHENSION", "LISTENING", "PODCAST_COMPREHENSION" -> C1SkillDomain.LISTENING
        "READING", "READING_COMPREHENSION", "ARTICLE_COMPREHENSION", "EXTERNAL_READING" -> C1SkillDomain.READING
        "PHONEME_PRONUNCIATION", "LIVE_ROLEPLAY", "SPONTANEOUS_SPEAKING",
        "HUMAN_SPEAKING_BENCHMARK" -> C1SkillDomain.SPEAKING
        "WRITING" -> C1SkillDomain.WRITING
        "SRS_RECALL", "VOCABULARY_RECALL", "VOCABULARY_CUED_RECALL",
        "VOCABULARY_PRODUCTION", "PERSONAL_VOCAB_SELF_REVIEW" -> C1SkillDomain.VOCABULARY
        "SITUATION_SPEAKING", "MEDIATION", "PRAGMATICS" -> C1SkillDomain.PRAGMATICS
        "TRANSFER", "SPEAKING_TRANSFER", "DELAYED_TRANSFER" -> C1SkillDomain.TRANSFER
        "DELAYED_RECALL" -> C1SkillDomain.RETENTION
        "QUIZ" -> when (pillarId) {
            C1Pillar.NOMEN_VERB.id -> C1SkillDomain.VOCABULARY
            C1Pillar.MODALPARTIKELN.id -> C1SkillDomain.PRAGMATICS
            else -> C1SkillDomain.GRAMMAR
        }
        else -> null
    }

    /** Valid, unassisted, scored observations with the skill they measure (shared by [summarize] and abilities). */
    fun scoredBySkill(observations: List<LearningObservationEntity>): List<Pair<C1SkillDomain, LearningObservationEntity>> =
        observations
            .filter { it.isValid && it.scorePercent != null && !isAssisted(it.dimensionsJson) }
            .mapNotNull { observation ->
                val skill = C1SkillDomain.fromId(observation.skillId)
                    ?: skillFor(observation.taskType, observation.pillarId)
                    ?: return@mapNotNull null
                skill to observation
            }

    /** Precision-weighted ability per skill (12 Dec 2026, [SkillAbilityEstimator]). */
    fun abilities(observations: List<LearningObservationEntity>, nowMs: Long): Map<C1SkillDomain, SkillAbility> =
        SkillAbilityEstimator.estimate(
            scoredBySkill(observations).map { (skill, o) ->
                SkillAbilityEstimator.Observation(
                    skill, o.scorePercent ?: 0, o.confidence, o.createdAt, o.taskType, o.evaluatorVersion
                )
            },
            nowMs
        )

    fun summarize(observations: List<LearningObservationEntity>): List<SkillEvidenceSnapshot> {
        val scored = scoredBySkill(observations)

        return C1SkillDomain.entries.map { skill ->
            val allRecords = scored
                .filter { it.first == skill }
                .map { it.second }
                .sortedBy { it.createdAt }
            val records = allRecords.distinctBy { observation ->
                if (
                    (observation.taskType.equals("QUIZ", ignoreCase = true) ||
                        observation.taskType.equals("READING_COMPREHENSION", ignoreCase = true) ||
                        observation.taskType.equals("DELAYED_TRANSFER", ignoreCase = true)) &&
                    "#template=" in observation.itemVersion
                ) {
                    "${observation.taskType}:${observation.itemVersion}"
                } else {
                    observation.observationId
                }
            }
            val recent = records.takeLast(8)
            fun weightedScore(items: List<LearningObservationEntity>): Double? {
                val scoredItems = items.mapNotNull { item ->
                    item.scorePercent?.let { score -> score to item.confidence.coerceIn(0f, 1f) }
                }
                val totalWeight = scoredItems.sumOf { it.second.toDouble() }
                return scoredItems.takeIf { totalWeight > 0.0 }?.let { weighted ->
                    weighted.sumOf { (score, weight) -> score * weight.toDouble() } / totalWeight
                }
            }
            val score = weightedScore(recent)
            val recentChange = if (recent.size >= 4) {
                val split = recent.size / 2
                val earlier = weightedScore(recent.take(split))
                val later = weightedScore(recent.drop(split))
                if (earlier != null && later != null) (later - earlier).roundToInt() else null
            } else if (recent.size >= 2) {
                val previous = weightedScore(recent.dropLast(1))
                val latest = weightedScore(recent.takeLast(1))
                if (previous != null && latest != null) (latest - previous).roundToInt() else null
            } else {
                null
            }
            val primaryPillar = recent
                .mapNotNull { it.pillarId }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?.let { id -> C1Pillar.entries.firstOrNull { it.id == id } }
            val weakestDimension = recent
                .flatMap { observation ->
                    parseDimensionScores(observation.dimensionsJson).map { (key, value) ->
                        Triple(key, value, observation.confidence.coerceIn(0f, 1f))
                    }
                }
                .groupBy { it.first }
                .mapValues { (_, entries) ->
                    val totalWeight = entries.sumOf { it.third.toDouble() }
                    if (totalWeight > 0.0) {
                        (entries.sumOf { it.second * it.third.toDouble() } / totalWeight).roundToInt()
                    } else {
                        entries.map { it.second }.average().roundToInt()
                    }
                }
                .minByOrNull { it.value }

            SkillEvidenceSnapshot(
                skill = skill,
                assessmentCount = records.size,
                averageScorePercent = score?.roundToInt(),
                latestScorePercent = recent.lastOrNull()?.scorePercent,
                recentChangePoints = recentChange,
                meanConfidence = recent.takeIf { it.isNotEmpty() }?.map { it.confidence }?.average()?.toFloat(),
                lastObservedAt = recent.lastOrNull()?.createdAt,
                primaryPillar = primaryPillar,
                weakestDimension = weakestDimension?.key,
                weakestDimensionScorePercent = weakestDimension?.value
            )
        }
    }

    fun createPlan(evidence: List<SkillEvidenceSnapshot>): AdaptiveRemediationPlan? {
        val focus = evidence
            .filter {
                val avg = it.averageScorePercent
                it.assessmentCount >= 2 && avg != null && avg < 82
            }
            .minWithOrNull(
                compareBy<SkillEvidenceSnapshot> { it.averageScorePercent }
                    .thenByDescending { it.recentChangePoints ?: Int.MIN_VALUE }
                    .thenByDescending { it.meanConfidence ?: 0f }
            ) ?: return if (evidence.none { it.assessmentCount > 0 }) {
                createReadingBaselinePlan()
            } else {
                null
            }

        val average = requireNotNull(focus.averageScorePercent)
        val targetPillar = focus.primaryPillar ?: defaultPillar(focus.skill)
        val scaffolding = when {
            average < 55 -> 2
            average < 75 -> 1
            else -> 0
        }

        val objective = when (focus.skill) {
            C1SkillDomain.LISTENING -> "Sprecherhaltung, Kontrastsignale und implizite Schlussfolgerungen sicher unterscheiden."
            C1SkillDomain.READING -> "Kernaussage, Argumentationsstruktur und implizite Position in einem neuen Text sicher erschließen."
            C1SkillDomain.SPEAKING -> "Die diagnostizierte Laut- und Sprechflussanforderung in einer freien Äußerung präzise umsetzen."
            C1SkillDomain.WRITING -> "Die schwächste bewertete Schreibdimension gezielt in einem argumentativen C1-Absatz verbessern."
            C1SkillDomain.GRAMMAR -> "Das diagnostizierte Satzbau- oder Flexionsmuster in neuen C1-Sätzen korrekt abrufen."
            C1SkillDomain.VOCABULARY -> "Bedeutung, Rektion und Register der schwächsten Kollokation im Kontext sicher abrufen."
            C1SkillDomain.PRAGMATICS -> "Intention, Register und Gesprächswirkung in einer kontextgebundenen Reaktion passend steuern."
            C1SkillDomain.TRANSFER -> "Die geübte Sprachhandlung in einen neuen, nicht eingeübten Kontext übertragen."
            C1SkillDomain.COLLOCATIONS -> "Feste Wortverbindungen in Bedeutung, Rektion und Register sicher kombinieren."
            C1SkillDomain.RETENTION -> "Bekannte Kollokationen nach zeitlichem Abstand ohne Hinweis zuverlässig abrufen."
        }
        val dimensionTarget = focus.weakestDimension?.let { dimension ->
            "$dimension (${focus.weakestDimensionScorePercent}%)"
        }
        val targetedObjective = if (dimensionTarget == null) objective else {
            "$objective Schwerpunkt: $dimensionTarget."
        }
        val constraint = when (focus.skill) {
            C1SkillDomain.LISTENING -> "Erster Durchgang ohne Transkript; benenne anschließend Haltung und ein hörbares Kontrastsignal."
            C1SkillDomain.READING -> "Lies einen neuen Text ohne Wörterbuch; markiere These, Beleg und ein kontextuell erschließbares Schlüsselwort."
            C1SkillDomain.SPEAKING -> "Antworte frei in 30–60 Sekunden; verwende die Zielform einmal, ohne einen Beispielsatz abzulesen."
            C1SkillDomain.WRITING -> "Schreibe 80–120 Wörter; überarbeite nur die diagnostizierte Dimension und markiere den Beleg."
            C1SkillDomain.GRAMMAR -> "Löse drei neue Satzkontexte ohne Regelhinweis; begründe danach das tragende Strukturmerkmal."
            C1SkillDomain.VOCABULARY -> "Vervollständige eine neue Kollokation und formuliere damit einen eigenen Satz im passenden Register."
            C1SkillDomain.PRAGMATICS -> "Reagiere auf einen Gegenimpuls; signalisiere zuerst Verständnis und formuliere dann eine passende Nuance."
            C1SkillDomain.TRANSFER -> "Bearbeite eine neue Situation mit veränderter Rolle und Zielsetzung, ohne die Übungsformulierung zu übernehmen."
            C1SkillDomain.COLLOCATIONS -> "Vervollständige zwei neue Kollokationen und setze sie in je einem eigenen C1-Satz ein."
            C1SkillDomain.RETENTION -> "Rufe die Bedeutung und Rektion einer bekannten Kollokation ohne Karte oder Hinweis ab."
        }
        val targetedConstraint = if (dimensionTarget == null) constraint else {
            "$constraint Zielbereich: $dimensionTarget."
        }
        val retryRule = if (average < 65) {
            "Bei einem Fehlversuch einmal eine abgestufte Hinweiskarte geben und mit einem neuen Parallelitem erneut prüfen."
        } else {
            "Bei einem Fehlversuch einmal einen knappen Strukturhinweis geben und mit einem neuen Parallelitem prüfen."
        }
        val delayedTransfer = when (focus.skill) {
            C1SkillDomain.LISTENING -> "Nach mindestens 24 Stunden einen unbekannten Sprecher mit derselben Hörabsicht beurteilen."
            C1SkillDomain.READING -> "Nach mindestens 24 Stunden die Argumentationsstruktur eines neuen Textes aus einem anderen Themenbereich erschließen."
            C1SkillDomain.SPEAKING -> "Nach mindestens 24 Stunden dieselbe Zielfertigkeit in einer neuen spontanen Gesprächssituation zeigen."
            C1SkillDomain.WRITING -> "Nach mindestens 24 Stunden einen neuen Schreibimpuls mit derselben Argumentationsanforderung bearbeiten."
            C1SkillDomain.GRAMMAR -> "Nach mindestens 24 Stunden das Muster in einem neuen Satzkontext ohne Hinweis abrufen."
            C1SkillDomain.VOCABULARY -> "Nach mindestens 24 Stunden die Kollokation in einem neuen Registerkontext produktiv verwenden."
            C1SkillDomain.PRAGMATICS -> "Nach mindestens 24 Stunden auf einen neuen Gesprächsgegenstand mit derselben kommunikativen Funktion reagieren."
            C1SkillDomain.TRANSFER -> "Nach mindestens 24 Stunden die Sprachhandlung in einer neuen Rolle ohne Vorentlastung zeigen."
            C1SkillDomain.COLLOCATIONS -> "Nach mindestens 24 Stunden dieselbe Kollokation in einem neuen Registerkontext produzieren."
            C1SkillDomain.RETENTION -> "Nach mindestens 48 Stunden dieselbe Kollokation in einem neuen Beispielsatz abrufen."
        }
        val change = focus.recentChangePoints?.let { " · letzte Veränderung ${if (it >= 0) "+" else ""}$it Punkte" }.orEmpty()
        return AdaptiveRemediationPlan(
            planId = "${focus.skill.id.lowercase()}_${focus.lastObservedAt ?: "baseline"}",
            skill = focus.skill,
            targetPillar = targetPillar,
            evidenceCount = focus.assessmentCount,
            evidenceSummaryDe = buildString {
                append("${focus.skill.labelDe}: Ø $average% aus ${focus.assessmentCount} gültigen Bewertungen$change.")
                dimensionTarget?.let { append(" Schwächste Dimension: $it.") }
            },
            objectiveDe = targetedObjective,
            scaffoldingLevel = scaffolding,
            taskConstraintDe = targetedConstraint,
            successCriteriaDe = "Mindestens ${if (average < 65) 80 else 82}% in zwei neuen, unabhängigen Aufgaben; keine Aktivitätspunkte als Masterynachweis.",
            minimumScorePercent = if (average < 65) 80 else 82,
            maxAttempts = 2,
            retryRuleDe = retryRule,
            delayedTransferTaskDe = delayedTransfer,
            transferDelayHours = 24,
            interventionType = when {
                average < 55 -> AdaptiveInterventionType.VISUAL_EXPLANATION
                focus.skill == C1SkillDomain.SPEAKING || focus.skill == C1SkillDomain.WRITING ->
                    AdaptiveInterventionType.SCAFFOLDED_RETRIEVAL
                focus.skill == C1SkillDomain.READING || focus.skill == C1SkillDomain.LISTENING ->
                    AdaptiveInterventionType.AUTHENTIC_CONTEXT
                else -> AdaptiveInterventionType.CONTRASTIVE_REPAIR
            },
            remediationSteps = buildRemediationSteps(
                focus.skill,
                targetPillar,
                when {
                    average < 55 -> AdaptiveInterventionType.VISUAL_EXPLANATION
                    focus.skill == C1SkillDomain.SPEAKING || focus.skill == C1SkillDomain.WRITING ->
                        AdaptiveInterventionType.SCAFFOLDED_RETRIEVAL
                    focus.skill == C1SkillDomain.READING || focus.skill == C1SkillDomain.LISTENING ->
                        AdaptiveInterventionType.AUTHENTIC_CONTEXT
                    else -> AdaptiveInterventionType.CONTRASTIVE_REPAIR
                },
                scaffolding
            )
        )
    }

    fun shouldRetry(plan: AdaptiveRemediationPlan, attemptsUsed: Int, scorePercent: Int): Boolean =
        attemptsUsed < plan.maxAttempts && scorePercent < plan.minimumScorePercent

    private fun createReadingBaselinePlan(): AdaptiveRemediationPlan =
        AdaptiveRemediationPlan(
            planId = "reading_baseline_${System.currentTimeMillis()}",
            skill = C1SkillDomain.READING,
            targetPillar = C1Pillar.RHETORIK,
            evidenceCount = 0,
            evidenceSummaryDe = "Für das Leseverstehen liegt noch keine bewertete Aufgabe vor; diese Einheit ermittelt nur deinen persönlichen Ausgangspunkt.",
            objectiveDe = "Hauptaussage, Argumentationsbezug und eine textgestützte Schlussfolgerung in einem neuen C1-Text erfassen.",
            scaffoldingLevel = 0,
            taskConstraintDe = "Lies den neu verfassten Text ohne Wörterbuch und beantworte drei unterschiedliche Verständnisfragen.",
            successCriteriaDe = "Drei Antworten werden als persönlicher Ausgangswert gespeichert; daraus allein wird keine Mastery abgeleitet.",
            minimumScorePercent = 67,
            maxAttempts = 1,
            retryRuleDe = "Bei unzureichender Evidenz wird kein Score gespeichert; der Controller erstellt später einen neuen Text.",
            delayedTransferTaskDe = "Nach mindestens 24 Stunden die Argumentation eines neuen Textes aus einem anderen Themenbereich erschließen.",
            transferDelayHours = 24,
            interventionType = AdaptiveInterventionType.AUTHENTIC_CONTEXT,
            remediationSteps = buildRemediationSteps(
                C1SkillDomain.READING,
                C1Pillar.RHETORIK,
                AdaptiveInterventionType.AUTHENTIC_CONTEXT,
                0
            )
        )

    private fun defaultPillar(skill: C1SkillDomain): C1Pillar = when (skill) {
        C1SkillDomain.LISTENING -> C1Pillar.RHETORIK
        C1SkillDomain.READING -> C1Pillar.RHETORIK
        C1SkillDomain.SPEAKING -> C1Pillar.MODALPARTIKELN
        C1SkillDomain.WRITING -> C1Pillar.RHETORIK
        C1SkillDomain.GRAMMAR -> C1Pillar.SATZGEFUEGE
        C1SkillDomain.VOCABULARY -> C1Pillar.NOMEN_VERB
        C1SkillDomain.PRAGMATICS -> C1Pillar.MODALPARTIKELN
        C1SkillDomain.TRANSFER -> C1Pillar.RHETORIK
        C1SkillDomain.COLLOCATIONS -> C1Pillar.NOMEN_VERB
        C1SkillDomain.RETENTION -> C1Pillar.NOMEN_VERB
    }

    private fun isAssisted(dimensionsJson: String): Boolean = try {
        JSONObject(dimensionsJson).optBoolean("assisted", false)
    } catch (_: JSONException) {
        false
    }

    private fun parseDimensionScores(json: String): Map<String, Int> = try {
        val dimensions = JSONObject(json)
        dimensions.keys().asSequence().mapNotNull { key ->
            val value = dimensions.opt(key) as? Number ?: return@mapNotNull null
            val score = value.toDouble()
            if (score.isFinite() && score in 10.0..100.0) key to score.roundToInt() else null
        }.toMap()
    } catch (_: JSONException) {
        emptyMap()
    }
}