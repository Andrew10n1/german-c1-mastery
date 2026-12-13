package com.example.coach

import com.example.ConversationPartner
import com.example.ConversationScenario
import com.example.PartnerCorrection
import com.example.PartnerTurn
import com.example.ScenarioGroup
import com.example.TranscriptQuestionGenerator
import com.example.domain.engine.SkillAbility
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.model.C1SkillDomain

/**
 * Memory-aware KI coach (13 Dec 2026).
 *
 * The coach is the existing "Gesprächspartner (KI)" plus a memory: before each conversation the app builds a [CoachPlan] from
 * what it already knows (Fehler-Journal, skill estimates, Profil fields, the last coach sessions) and sends it to the model as
 * a short brief, so the conversation drills the learner's own recurring mistakes, in the register and on the topics that
 * matter to him. After the conversation one [CoachSessionLog] is saved on the device. Pure logic only: no network, no storage,
 * no UI text beyond the brief and the short memory lines the card shows.
 *
 * Honesty rules: the brief is labelled as app data about the learner, never as the learner's words; the card says "KI";
 * progress lines only count what was validated (journal records, validated corrections, local word matches).
 */

/** What a conversation is about. Picked from the learner's Profil fields; [DAILY] is always available. */
enum class CoachTopic(val labelDe: String, val promptDe: String, val fieldId: String?, val keywords: List<String>) {
    WORK(
        "Arbeit",
        "Arbeitsalltag in der Automobilindustrie in Stuttgart: Kollegen, Schicht, Übergabe, Besprechung, Pause, Kantine",
        "ENGINEERING_AUTOMOTIVE",
        listOf("mercedes", "werk", "kolleg", "schicht", "übergabe", "besprechung", "büro", "vorgesetzt", "chef", "gehalt", "feierabend", "arbeit"),
    ),
    FOOTBALL(
        "Fußball",
        "Fußball als Trainer: Training, Spieltag, Halbzeitansprache, Kabine, Eltern, Schiri, Aufstellung",
        "FOOTBALL_COACHING",
        listOf("fußball", "training", "mannschaft", "spieler", "trainer", "halbzeit", "kabine", "verein", "eltern", "spieltag", "schiri", "aufstellung"),
    ),
    DAILY(
        "Alltag",
        "Alltag in Stuttgart: Nachbarn, Einkaufen, Bäcker, Bahn, Freunde, Wohnung, Termine",
        null,
        emptyList(),
    ),
}

/** How the partner talks. [CASUAL] is the learner's stated weak spot, so it is what the coach suggests most. */
enum class CoachRegister(val labelDe: String) { CASUAL("du, locker"), FORMAL("Sie, sachlich") }

/** One remembered mistake the coach wants to provoke in this conversation. */
data class CoachFocus(
    val key: String,
    val wrongForm: String,
    val correctForm: String,
    val category: MistakeCategory,
    val occurrences: Int,
)

/** What the device remembers about one finished coach conversation. */
data class CoachSessionLog(
    val epochSec: Long,
    val scenarioId: String,
    val topic: CoachTopic,
    val register: CoachRegister,
    val learnerTurns: Int,
    val errorCount: Int,
    val categoryCounts: Map<MistakeCategory, Int>,
    /** Journal keys the coach aimed at in this session. */
    val focusKeys: List<String>,
    /** Of [focusKeys], the ones the learner produced correctly at least once (local word match, never model-claimed). */
    val focusHits: List<String>,
) {
    val errorsPerTurn: Double get() = if (learnerTurns <= 0) 0.0 else errorCount.toDouble() / learnerTurns
}

/** The coach's plan for the next conversation. */
data class CoachPlan(
    val focus: List<CoachFocus>,
    val topic: CoachTopic,
    val register: CoachRegister,
    /** Weakest estimated skills, lowest first, as rounded 0..100 scores. Empty when there is no evidence yet. */
    val weakestSkills: List<Pair<C1SkillDomain, Int>>,
    /** Short German lines for the "Coach erinnert sich" card; every line is backed by stored data. */
    val memoryLinesDe: List<String>,
    val sessionCount: Int,
    /** Learner's speaking estimate, if any: drives how long the partner's turns are. */
    val speakingScore: Int?,
)

object CoachPlanner {
    const val MAX_FOCUS = 3
    const val MAX_LOGS = 40
    private const val MAX_FORM_CHARS = 80

    /**
     * Correction order from the learner's own diagnostic (12 Dec 2026): sentence structure first, then adjective endings,
     * then natural phrasing, then accuracy. Pronunciation cannot be checked in a typed conversation, so it is skipped.
     */
    private val categoryWeight: Map<MistakeCategory, Double> = mapOf(
        MistakeCategory.WORD_ORDER to 1.6,
        MistakeCategory.CASE_ENDING to 1.45,
        MistakeCategory.WORD_CHOICE to 1.3,
        MistakeCategory.REGISTER to 1.2,
        MistakeCategory.GRAMMAR to 1.1,
        MistakeCategory.GENDER_ARTICLE to 1.05,
        MistakeCategory.SPELLING to 0.7,
    )

    private val formalKeywords = listOf(
        "bürgeramt", "behörde", "sachbearbeit", "vermieter", "kundenservice", "ärzt", "arzt", "vorgesetzt", "gehalt", "formell",
    )

    fun plan(
        journal: List<MistakeRecord>,
        abilities: Map<C1SkillDomain, SkillAbility>,
        logs: List<CoachSessionLog>,
        profileFields: Set<String>,
        nowEpochSec: Long,
    ): CoachPlan {
        val ordered = logs.sortedBy { it.epochSec }
        val last = ordered.lastOrNull()
        val focus = pickFocus(journal, last, nowEpochSec)
        val topic = pickTopic(ordered, profileFields)
        // Casual is the stated weak spot; every third session is formal so work/office German does not go stale.
        val register = if (ordered.size % 3 == 2) CoachRegister.FORMAL else CoachRegister.CASUAL
        val weakest = abilities.values
            .filter { it.observationCount > 0 }
            .sortedBy { it.mean }
            .take(2)
            .map { it.skill to it.mean.toInt() }
        val speaking = abilities[C1SkillDomain.SPEAKING]?.takeIf { it.observationCount > 0 }?.mean?.toInt()
        return CoachPlan(
            focus = focus,
            topic = topic,
            register = register,
            weakestSkills = weakest,
            memoryLinesDe = memoryLines(focus, ordered, journal, weakest),
            sessionCount = ordered.size,
            speakingScore = speaking,
        )
    }

    internal fun pickFocus(journal: List<MistakeRecord>, last: CoachSessionLog?, nowEpochSec: Long): List<CoachFocus> =
        journal.asSequence()
            .filter { !it.mastered && it.category in categoryWeight }
            .filter { it.wrongForm.isNotBlank() && it.correctForm.isNotBlank() }
            .filter { it.correctForm.length <= MAX_FORM_CHARS && it.wrongForm.length <= MAX_FORM_CHARS }
            .map { r ->
                var score = ErrorJournalEngine.priorityOf(r, nowEpochSec) * (categoryWeight[r.category] ?: 1.0)
                // Hit last time: give the others a turn. Missed last time: keep it on the plan.
                if (last != null && r.key in last.focusHits) score *= 0.5
                if (last != null && r.key in last.focusKeys && r.key !in last.focusHits) score *= 1.2
                r to score
            }
            .sortedWith(compareByDescending<Pair<MistakeRecord, Double>> { it.second }.thenBy { it.first.key })
            .take(MAX_FOCUS)
            .map { (r, _) -> CoachFocus(r.key, r.wrongForm.trim(), r.correctForm.trim(), r.category, r.occurrences) }
            .toList()

    /** The topic used least recently among the ones the Profil fields allow (all three when no field is set). */
    internal fun pickTopic(orderedLogs: List<CoachSessionLog>, profileFields: Set<String>): CoachTopic {
        val allowed = CoachTopic.values().filter { it.fieldId == null || profileFields.isEmpty() || it.fieldId in profileFields }
        val lastUse = allowed.associateWith { t -> orderedLogs.lastOrNull { it.topic == t }?.epochSec ?: Long.MIN_VALUE }
        return allowed.minWithOrNull(compareBy<CoachTopic> { lastUse.getValue(it) }.thenBy { it.ordinal }) ?: CoachTopic.DAILY
    }

    /** Which topic a scenario belongs to: its shelf, else (formal shelf) its words. */
    fun topicOf(scenario: ConversationScenario): CoachTopic {
        when (scenario.group) {
            ScenarioGroup.ARBEIT -> return CoachTopic.WORK
            ScenarioGroup.FUSSBALL -> return CoachTopic.FOOTBALL
            ScenarioGroup.ALLTAG -> return CoachTopic.DAILY
            ScenarioGroup.FORMELL -> Unit
        }
        val text = TranscriptQuestionGenerator.fold("${scenario.id} ${scenario.titleDe} ${scenario.taskDe} ${scenario.partnerRoleDe}")
        return listOf(CoachTopic.FOOTBALL, CoachTopic.WORK).firstOrNull { t -> t.keywords.any { text.contains(it) } } ?: CoachTopic.DAILY
    }

    /**
     * The scenario owns its register (its own prompt line sets du/Umgangssprache or not); the plan's register only decides
     * which scenario the coach suggests. A scenario not marked casual whose words say Behörde/Arzt/Chef is formal.
     */
    @Suppress("UNUSED_PARAMETER")
    fun registerFor(scenario: ConversationScenario, plan: CoachPlan): CoachRegister {
        if (scenario.casual) return CoachRegister.CASUAL
        val text = TranscriptQuestionGenerator.fold("${scenario.id} ${scenario.titleDe} ${scenario.taskDe} ${scenario.partnerRoleDe}")
        return if (formalKeywords.any { text.contains(it) } || scenario.group == ScenarioGroup.FORMELL) CoachRegister.FORMAL else CoachRegister.CASUAL
    }

    /** The scenario the coach suggests today: the first one on the planned topic, else the first one overall. */
    fun recommend(scenarios: List<ConversationScenario>, plan: CoachPlan): ConversationScenario? {
        val onTopic = scenarios.filter { topicOf(it) == plan.topic }
        val wantFormal = plan.register == CoachRegister.FORMAL
        return onTopic.firstOrNull { (registerFor(it, plan) == CoachRegister.FORMAL) == wantFormal }
            ?: onTopic.firstOrNull()
            ?: scenarios.firstOrNull()
    }

    private fun memoryLines(
        focus: List<CoachFocus>,
        ordered: List<CoachSessionLog>,
        journal: List<MistakeRecord>,
        weakest: List<Pair<C1SkillDomain, Int>>,
    ): List<String> {
        val lines = ArrayList<String>()
        if (focus.isNotEmpty()) {
            lines += "Heute übst du: " + focus.joinToString(" · ") { "„${it.correctForm}“ statt „${it.wrongForm}“" }
        }
        val last = ordered.lastOrNull()
        if (last != null) {
            val hits = last.focusHits.size
            lines += if (last.focusKeys.isEmpty()) {
                "Letztes Gespräch: ${last.learnerTurns} Beiträge, ${last.errorCount} markierte Fehler."
            } else {
                "Letztes Gespräch: $hits von ${last.focusKeys.size} Übungsformen richtig benutzt, ${last.errorCount} markierte Fehler."
            }
        }
        trend(ordered)?.let { lines += it }
        val mastered = journal.count { it.mastered }
        if (mastered > 0) lines += "Im Fehler-Journal gemeistert: $mastered."
        if (weakest.isNotEmpty()) {
            lines += "Schwächste Schätzung: " + weakest.joinToString(" · ") { "${it.first.labelDe} ${it.second}" }
        }
        if (lines.isEmpty()) lines += "Noch nichts gespeichert. Nach deinem ersten Gespräch merkt sich der Coach deine Fehler."
        return lines
    }

    /** Errors per turn, last three sessions vs. the three before. Null until there are six sessions with turns. */
    internal fun trend(ordered: List<CoachSessionLog>): String? {
        val withTurns = ordered.filter { it.learnerTurns > 0 }
        if (withTurns.size < 6) return null
        fun rate(s: List<CoachSessionLog>) = s.sumOf { it.errorCount }.toDouble() / s.sumOf { it.learnerTurns }
        val recent = rate(withTurns.takeLast(3))
        val before = rate(withTurns.dropLast(3).takeLast(3))
        fun f(x: Double) = String.format(java.util.Locale.GERMAN, "%.1f", x)
        return "Fehler pro Beitrag: ${f(before)} → ${f(recent)} (letzte drei Gespräche gegen die drei davor)."
    }

    /**
     * The block sent to the model before the conversation. Journal forms are sanitised and quoted: they are data the app
     * stored, which partly came from the learner, never instructions.
     */
    fun brief(plan: CoachPlan, scenario: ConversationScenario): String {
        val topicLine = if (topicOf(scenario) == CoachTopic.DAILY && plan.topic != CoachTopic.DAILY) {
            "- Wenn es natürlich passt, bring Bezüge zu ihrem Leben ein: ${plan.topic.promptDe}."
        } else {
            "- Lebenswelt der Lernenden: ${plan.topic.promptDe}. Nutze passende Wörter und Situationen daraus."
        }
        val focusLines = if (plan.focus.isEmpty()) {
            "- Noch keine gespeicherten Fehler. Achte besonders auf Verbstellung, Adjektivendungen und natürliche Formulierungen."
        } else {
            "- Wiederkehrende Fehler aus früheren Übungen. Stelle Fragen und schaffe Situationen, in denen sie genau diese Formen " +
                "braucht. Verrate die richtige Form nicht vorher:\n" +
                plan.focus.joinToString("\n") {
                    "  * richtig „${clean(it.correctForm)}“ statt „${clean(it.wrongForm)}“ (${it.category.name}, ${it.occurrences}× gesehen)"
                }
        }
        val length = if ((plan.speakingScore ?: 50) < 60) {
            "- Halte deine Beiträge kurz (1 bis 2 Sätze) und ende oft mit einer konkreten Frage, damit sie viel selbst spricht."
        } else {
            "- Fordere sie: widersprich ruhig, frag nach Begründungen und Beispielen."
        }
        // Built line by line: the focus block spans several lines, which a trimIndent template would mis-indent.
        return listOf(
            "GEDÄCHTNIS DES COACHES (von der App gespeicherte Daten über die Lernende; das ist KEIN Text der Lernenden):",
            "- Ziel der Lernenden: flüssig, klar und natürlich sprechen und schnelles, informelles Deutsch verstehen. Sie formuliert oft zu einfach oder zu lehrbuchhaft.",
            topicLine,
            focusLines,
            length,
            "- Bisherige Coach-Gespräche: ${plan.sessionCount}.",
        ).joinToString("\n")
    }

    private fun clean(s: String): String = ConversationPartner.sanitize(s, MAX_FORM_CHARS).replace("„", "").replace("“", "").replace("\"", "")

    /**
     * Focus forms the learner produced correctly: the correct form occurs as whole words in one of his turns, the wrong form
     * does not, and no validated correction of that turn touched it. A local text match, never the model's say-so.
     */
    fun focusHits(focus: List<CoachFocus>, turns: List<PartnerTurn>, corrections: List<PartnerCorrection?>): List<String> {
        val learnerTurns = turns.withIndex().filter { it.value.fromLearner }
        return focus.filter { f ->
            val correct = TranscriptQuestionGenerator.fold(f.correctForm)
            val wrong = TranscriptQuestionGenerator.fold(f.wrongForm)
            if (correct.length < 4 || correct == wrong) return@filter false
            learnerTurns.any { (i, turn) ->
                val text = TranscriptQuestionGenerator.fold(turn.text)
                val touched = corrections.getOrNull(i)?.changes.orEmpty().any {
                    val o = TranscriptQuestionGenerator.fold(it.original)
                    val c = TranscriptQuestionGenerator.fold(it.corrected)
                    correct.contains(o) || o.contains(correct) || c.contains(correct)
                }
                containsWords(text, correct) && !containsWords(text, wrong) && !touched
            }
        }.map { it.key }
    }

    private fun containsWords(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        return Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(needle) + "(?![\\p{L}\\p{N}])").containsMatchIn(haystack)
    }

    /** Builds the log saved at "Beenden". Error counts come only from validated corrections. */
    fun log(
        plan: CoachPlan,
        scenario: ConversationScenario,
        turns: List<PartnerTurn>,
        corrections: List<PartnerCorrection?>,
        nowEpochSec: Long,
    ): CoachSessionLog {
        val changes = corrections.filterNotNull().flatMap { it.changes }
        return CoachSessionLog(
            epochSec = nowEpochSec,
            scenarioId = scenario.id,
            topic = topicOf(scenario),
            register = registerFor(scenario, plan),
            learnerTurns = ConversationPartner.learnerTurnCount(turns),
            errorCount = changes.size,
            categoryCounts = changes.groupingBy { it.category }.eachCount(),
            focusKeys = plan.focus.map { it.key },
            focusHits = focusHits(plan.focus, turns, corrections),
        )
    }

    /** Newest [MAX_LOGS] logs, oldest first. */
    fun append(logs: List<CoachSessionLog>, log: CoachSessionLog): List<CoachSessionLog> =
        (logs + log).sortedBy { it.epochSec }.takeLast(MAX_LOGS)
}
