package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.C1SkillDomain

/**
 * Learner-state and evidence pipeline (owner spec 25 Nov 2026: "Build a reliable
 * learner-state and evidence pipeline before expanding the AI features").
 *
 * Pure domain logic over the already-collected longitudinal evidence
 * (learning_observations + mistake_ledger). It answers the coach's seven
 * questions without inventing data and without overreacting: a conclusion is
 * only drawn when enough observations support it, and the evidence behind each
 * claim travels with the answer (basisDe). No AI call, no Compose.
 */
object LearnerEvidenceEngine {

    private const val DAY_MS = 86_400_000L

    /** Minimum scored recent observations before a "struggling with X" claim. */
    private const val MIN_OBS_FOR_STRUGGLE = 3

    /** Minimum mistake occurrences before an archetype counts as recurring. */
    private const val MIN_OCCURRENCES_RECURRING = 2

    /** Minimum scored observations for a skill before "over-practiced" applies. */
    private const val MIN_OBS_FOR_OVERPRACTICE = 8

    /** Share of total observations above which a skill is over-represented. */
    private const val OVERPRACTICE_SHARE = 0.35

    /** Recent-average threshold below which a skill counts as struggling. */
    private const val STRUGGLE_THRESHOLD = 70

    data class SkillState(
        val skill: C1SkillDomain,
        val recentAverage: Int?,
        val monthAverage: Int?,
        val recentCount: Int,
        val totalCount: Int,
        /** recentAverage - monthAverage; positive = improving. */
        val changePoints: Int?
    )

    data class Insight(
        val skill: C1SkillDomain?,
        /** The coach's answer, in German. */
        val answerDe: String,
        /** The evidence behind the claim, in German. */
        val basisDe: String
    )

    data class LearnerEvidenceReport(
        /** Q1: what am I consistently struggling with? */
        val struggles: List<Insight>,
        /** Q2: knowledge gap or retrieval problem? */
        val diagnosis: Insight?,
        /** Q3: which mistakes are recurring? */
        val recurringMistakes: List<Insight>,
        /** Q4: what has improved over the past month? */
        val improvements: List<Insight>,
        /** Q5: what am I over-practicing? */
        val overPracticed: Insight?,
        /** Q6: what should I stop practicing? */
        val stopPracticing: Insight?,
        /** Q7: why is tomorrow's session designed this way? */
        val tomorrowRationaleDe: String,
        /** Today's headline focus, from the weakest evidenced skill (empty = not enough data). */
        val todayFocusDe: String = "",
        /** Why today's session is designed this way, citing the actual observation counts/scores. */
        val todayWhyDe: String = "",
        /** The raw evidence lines behind todayWhyDe, shown verbatim in the UI. */
        val todayWhyEvidence: List<String> = emptyList(),
        /** True when there is not yet enough evidence for most questions. */
        val insufficientData: Boolean
    )

    fun build(
        observations: List<LearningObservationEntity>,
        mistakes: List<MistakeLedgerEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        plannedSkillMix: List<C1SkillDomain> = emptyList()
    ): LearnerEvidenceReport {
        val valid = observations.filter { it.isValid && it.scorePercent != null }
        val monthCutoff = nowMillis - 30 * DAY_MS
        val recentCutoff = nowMillis - 7 * DAY_MS

        val bySkill = C1SkillDomain.entries.map { skill ->
            val obs = valid.filter { skillOf(it) == skill }.sortedBy { it.createdAt }
            val month = obs.filter { it.createdAt >= monthCutoff }.map { it.scorePercent!! }
            val recent = obs.filter { it.createdAt >= recentCutoff }.map { it.scorePercent!! }
            SkillState(
                skill = skill,
                monthAverage = month.takeIf { it.isNotEmpty() }?.average()?.toInt(),
                recentAverage = recent.takeIf { it.isNotEmpty() }?.average()?.toInt(),
                recentCount = recent.size,
                totalCount = obs.size,
                changePoints = if (recent.isNotEmpty() && month.isNotEmpty()) {
                    recent.average().toInt() - month.average().toInt()
                } else null
            )
        }.filter { it.totalCount > 0 }

        // Q1 — consistent struggle: weak recent scores with enough evidence.
        val struggles = bySkill
            .filter { it.recentCount >= MIN_OBS_FOR_STRUGGLE && (it.recentAverage ?: 100) < STRUGGLE_THRESHOLD }
            .sortedBy { it.recentAverage }
            .map { state ->
                Insight(
                    skill = state.skill,
                    answerDe = "Du kämpfst derzeit mit ${state.skill.labelDe} (${state.recentAverage}% in den letzten 7 Tagen).",
                    basisDe = "${state.recentCount} bewertete Beobachtungen, Durchschnitt ${state.recentAverage}%."
                )
            }

        // Q2 — knowledge gap vs retrieval problem: mistakes that persist after a
        // remediation pass point to gaps; fresh, unremediated ones point to
        // retrieval not yet being automatic.
        val unresolved = mistakes.filter { !it.isResolved && it.occurrences >= MIN_OCCURRENCES_RECURRING }
        val remediatedButFailing = unresolved.filter { it.remediationPasses > 0 }
        val diagnosis = when {
            unresolved.isEmpty() && mistakes.isEmpty() -> null
            unresolved.isNotEmpty() && remediatedButFailing.size >= (unresolved.size + 1) / 2 -> Insight(
                skill = null,
                answerDe = "Deine wiederkehrenden Fehler bleiben nach Erklärung bestehen – das spricht für Wissenslücken, nicht nur für Abrufprobleme.",
                basisDe = "${remediatedButFailing.size} von ${unresolved.size} wiederkehrenden Fehlern hatten schon eine Erklärung und traten trotzdem erneut auf."
            )
            unresolved.isNotEmpty() -> Insight(
                skill = null,
                answerDe = "Deine Fehler treten vor allem frisch auf: Du erkennst die Muster, der Abruf ist noch nicht sicher – eher Abrufproblem als Wissensloch.",
                basisDe = "${unresolved.size} wiederkehrende Fehler, überwiegend ohne vorherige Erklärung."
            )
            else -> Insight(
                skill = null,
                answerDe = "Keine offenen Fehlermuster – deine bisherigen Fehler wirken einzeln, nicht systematisch.",
                basisDe = "Fehler-Ledger ohne wiederkehrende Einträge."
            )
        }

        // Q3 — recurring mistakes from the ledger.
        val recurringMistakes = unresolved
            .sortedByDescending { it.occurrences }
            .take(3)
            .map { m ->
                Insight(
                    skill = null,
                    answerDe = "${m.archetypeId}: ${m.contextSnippet.ifBlank { m.mistakeKey }} – ${m.occurrences}× aufgetreten.",
                    basisDe = "Korrekt wäre „${m.correctForm}“. ${m.explanationDe}".trim()
                )
            }

        // Q4 — improvement over the past month.
        val improvements = bySkill
            .filter { it.totalCount >= MIN_OBS_FOR_STRUGGLE && (it.changePoints ?: 0) > 0 }
            .sortedByDescending { it.changePoints }
            .map { state ->
                Insight(
                    skill = state.skill,
                    answerDe = "${state.skill.labelDe} ist im Monat um ${state.changePoints} Punkte besser geworden (letzte Woche ${state.recentAverage}%).",
                    basisDe = "Monatsdurchschnitt ${state.monthAverage}% vs. letzte 7 Tage ${state.recentAverage}%, ${state.totalCount} Beobachtungen."
                )
            }

        // Q5/Q6 — over-practice: one skill dominating the observation mix while
        // already scoring well is effort that no longer pays.
        val totalObs = bySkill.sumOf { it.totalCount }
        val overPracticed = bySkill
            .filter { it.totalCount >= MIN_OBS_FOR_OVERPRACTICE && totalObs > 0 }
            .filter { it.totalCount.toDouble() / totalObs > OVERPRACTICE_SHARE }
            .filter { (it.recentAverage ?: 0) >= STRUGGLE_THRESHOLD }
            .maxByOrNull { it.totalCount }
            ?.let { state ->
                Insight(
                    skill = state.skill,
                    answerDe = "${state.skill.labelDe} nimmt ${((state.totalCount.toDouble() / totalObs) * 100).toInt()} % deiner bewerteten Übungen ein – bei ${state.recentAverage}% zuletzt.",
                    basisDe = "${state.totalCount} von $totalObs Beobachtungen; das Ergebnis liegt bereits im sicheren Bereich."
                )
            }
        val stopPracticing = overPracticed?.let { op ->
            Insight(
                skill = op.skill,
                answerDe = "${op.skill?.labelDe} vorerst auslassen.",
                basisDe = "Sicher beherrscht und überrepräsentiert im Übungsplan – die Zeit bringt woanders mehr."
            )
        }

        val tomorrowRationaleDe = buildTomorrowRationale(bySkill, struggles, overPracticed, unresolved.size, plannedSkillMix)
        val today = buildTodayFocus(bySkill, struggles, valid.size)

        return LearnerEvidenceReport(
            struggles = struggles,
            diagnosis = diagnosis,
            recurringMistakes = recurringMistakes,
            improvements = improvements,
            overPracticed = overPracticed,
            stopPracticing = stopPracticing,
            tomorrowRationaleDe = tomorrowRationaleDe,
            todayFocusDe = today.first,
            todayWhyDe = today.second,
            todayWhyEvidence = today.third,
            insufficientData = valid.size < MIN_OBS_FOR_STRUGGLE
        )
    }

    /**
     * Today's focus and its "Warum heute?" explanation (Heute surface). Every
     * claim cites the observation counts and averages it is derived from —
     * nothing here is generated reasoning. Returns (focus, why, evidenceLines).
     */
    private fun buildTodayFocus(
        states: List<SkillState>,
        struggles: List<Insight>,
        totalValid: Int
    ): Triple<String, String, List<String>> {
        if (totalValid < MIN_OBS_FOR_STRUGGLE) return Triple("", "", emptyList())
        val focus = struggles.firstOrNull()?.skill
            ?: states.maxByOrNull { it.totalCount }?.skill
            ?: return Triple("", "", emptyList())
        val state = states.first { it.skill == focus }
        val evidence = mutableListOf<String>()
        if (state.recentCount > 0 && state.recentAverage != null) {
            evidence += "${state.skill.labelDe}: ${state.recentCount} bewertete Übungen in den letzten 7 Tagen, Durchschnitt ${state.recentAverage}%."
        }
        if (state.monthAverage != null && state.recentAverage != null && state.changePoints != null && state.changePoints < 0) {
            evidence += "Gegenüber dem Monatsdurchschnitt (${state.monthAverage}%) um ${-state.changePoints} Punkte schwächer geworden."
        }
        if (state.recentCount in 1 until MIN_OBS_FOR_STRUGGLE) {
            evidence += "Noch nur ${state.recentCount} Beobachtung(en) – die Einordnung bleibt vorläufig."
        }
        val why = when {
            struggles.any { it.skill == focus } ->
                "Schwerpunkt ${focus.labelDe}: deine letzten ${state.recentCount} Ergebnisse liegen bei ${state.recentAverage}% – " +
                    "die Session übt genau diese Schwäche, statt das bereits Sichere noch einmal zu wiederholen."
            else ->
                "Schwerpunkt ${focus.labelDe}: dort hast du am meisten bewertete Übungen (${state.totalCount}) – " +
                    "der Plan vertieft dein aktuelles Thema, solange die Evidenz sich nicht ändert."
        }
        return Triple(focus.labelDe, why, evidence)
    }

        fun skillOf(observation: LearningObservationEntity): C1SkillDomain =
        observation.skillId?.let { id -> C1SkillDomain.entries.firstOrNull { it.id == id } }
            ?: C1SkillDomain.entries.firstOrNull { observation.taskType.contains(it.id, ignoreCase = true) }
            ?: C1SkillDomain.TRANSFER

    private fun buildTomorrowRationale(
        states: List<SkillState>,
        struggles: List<Insight>,
        overPracticed: Insight?,
        openMistakes: Int,
        plannedSkillMix: List<C1SkillDomain>
    ): String {
        val reasons = mutableListOf<String>()
        struggles.firstOrNull()?.skill?.let {
            reasons += "Schwerpunkt auf ${it.labelDe}, weil dort deine letzten Ergebnisse am schwächsten waren"
        }
        states.filter { (it.changePoints ?: 0) > 0 }.map { it.skill }.forEach {
            reasons += "${it.labelDe} nur als kurze Wiederholung, weil es sich verbessert"
        }
        overPracticed?.skill?.let { reasons += "${it.labelDe} bewusst reduziert, weil du es schon sicher und oft übst" }
        if (openMistakes > 0) reasons += "ein Abruf-Block für $openMistakes offene Fehlermuster"
        if (plannedSkillMix.isNotEmpty()) {
            reasons += "im Tagesplan gewichtet: ${plannedSkillMix.joinToString(", ") { it.labelDe }}"
        }
        if (reasons.isEmpty()) {
            return "Der Plan folgt deinem Lerndatum noch nicht – nach den ersten Sessions erkläre ich hier, warum jede Phase drin ist."
        }
        return "Morgen baue ich die Session so: " + reasons.joinToString("; ") +
            ". Keine täglich neue Zufallsplanung – dieselbe Evidenz, bis sie sich messbar ändert."
    }
}
