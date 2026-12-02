package com.example.domain.registerladder

/**
 * Register-Leiter (register ladder) — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * C1 means choosing the right register: colloquial, neutral or formal German
 * for the same concept. This package holds the ladder content and the pure
 * practice logic. Content here is authored (German usage knowledge), not
 * scraped or AI-generated at runtime.
 */

enum class RegisterLevel { COLLOQUIAL, NEUTRAL, FORMAL }

/** One concept expressed on all three rungs of the ladder. */
data class RegisterLadderEntry(
    val id: String,
    /** Short concept label, English gloss for orientation. */
    val concept: String,
    val colloquial: String,
    val neutral: String,
    val formal: String,
    /** One-line usage note (when the rungs differ in tone or setting). */
    val note: String,
) {
    fun expressionFor(level: RegisterLevel): String = when (level) {
        RegisterLevel.COLLOQUIAL -> colloquial
        RegisterLevel.NEUTRAL -> neutral
        RegisterLevel.FORMAL -> formal
    }
}

/** A generated practice question: pick the expression fitting a target register. */
data class RegisterQuizItem(
    val entryId: String,
    val concept: String,
    val targetLevel: RegisterLevel,
    val options: List<String>,
    val correctOption: String,
)

object RegisterLadder {

    /** Authored starter set: everyday C1 concepts with real register spread. */
    val entries: List<RegisterLadderEntry> = listOf(
        RegisterLadderEntry(
            id = "kuendigen",
            concept = "to quit a job",
            colloquial = "hinschmeißen",
            neutral = "kündigen",
            formal = "das Arbeitsverhältnis beenden",
            note = "\"Hinschmeißen\" klingt impulsiv; im Gespräch mit dem Chef \"kündigen\", im Brief die formale Variante.",
        ),
        RegisterLadderEntry(
            id = "sagen",
            concept = "to say / state",
            colloquial = "meinen",
            neutral = "sagen",
            formal = "äußern",
            note = "\"Meinen\" trägt oft Meinung, \"äußern\" gehört in offizielle Kontexte.",
        ),
        RegisterLadderEntry(
            id = "anfangen",
            concept = "to start",
            colloquial = "loslegen",
            neutral = "anfangen",
            formal = "beginnen",
            note = "\"Loslegen\" motiviert im Team, \"beginnen\" passt in Protokolle und Ansprachen.",
        ),
        RegisterLadderEntry(
            id = "fragen",
            concept = "to ask",
            colloquial = "nachhaken",
            neutral = "fragen",
            formal = "sich erkundigen",
            note = "\"Nachhaken\" heißt hartnäckig nachfragen; \"sich erkundigen\" ist höflich-distanziert.",
        ),
        RegisterLadderEntry(
            id = "beschweren",
            concept = "to complain",
            colloquial = "meckern",
            neutral = "sich beschweren",
            formal = "Beschwerde einreichen",
            note = "\"Meckern\" wirkt nörgelnd; \"Beschwerde einreichen\" ist der formale Vorgang.",
        ),
        RegisterLadderEntry(
            id = "helfen",
            concept = "to help",
            colloquial = "aushelfen",
            neutral = "helfen",
            formal = "Unterstützung leisten",
            note = "\"Aushelfen\" ist spontan und kurzfristig; \"Unterstützung leisten\" klingt institutionell.",
        ),
        RegisterLadderEntry(
            id = "geld",
            concept = "money",
            colloquial = "Kohle",
            neutral = "Geld",
            formal = "finanzielle Mittel",
            note = "\"Kohle\" nur unter Freunden; in Anträgen heißt es \"finanzielle Mittel\".",
        ),
        RegisterLadderEntry(
            id = "problem",
            concept = "problem",
            colloquial = "Ärger",
            neutral = "Problem",
            formal = "Problematik",
            note = "\"Ärger\" meint meist Konflikt mit jemandem; \"Problematik\" klingt analytisch.",
        ),
        RegisterLadderEntry(
            id = "verstehen",
            concept = "to understand",
            colloquial = "kapieren",
            neutral = "verstehen",
            formal = "nachvollziehen",
            note = "\"Kapieren\" ist salopp; \"nachvollziehen\" betont begründetes Verstehen.",
        ),
        RegisterLadderEntry(
            id = "treffen",
            concept = "to meet",
            colloquial = "sich treffen",
            neutral = "sich treffen mit",
            formal = "zusammenkommen",
            note = "Umgangssprachlich und neutral nah beieinander; \"zusammenkommen\" steht in Einladungen und Protokollen.",
        ),
        RegisterLadderEntry(
            id = "gut",
            concept = "very good",
            colloquial = "klasse",
            neutral = "sehr gut",
            formal = "hervorragend",
            note = "\"Klasse\" ist begeistert-salopp; \"hervorragend\" gehört in Zeugnisse und Bewertungen.",
        ),
        RegisterLadderEntry(
            id = "bescheid",
            concept = "to inform",
            colloquial = "Bescheid sagen",
            neutral = "informieren",
            formal = "in Kenntnis setzen",
            note = "\"Bescheid sagen\" ist alltäglich; \"in Kenntnis setzen\" steht in amtlichen Schreiben.",
        ),
    )

    fun byId(id: String): RegisterLadderEntry? = entries.firstOrNull { it.id == id }

    /**
     * Build a quiz item for [entryId] asking for the expression at [targetLevel].
     * Options: all three rungs of the same ladder, shuffled with [shuffleSeed]
     * for deterministic tests. The learner must attach the right register to
     * the same concept, which is what makes the distractors honest.
     */
    fun quizItem(entryId: String, targetLevel: RegisterLevel, shuffleSeed: Int = 0): RegisterQuizItem? {
        val entry = byId(entryId) ?: return null
        val correct = entry.expressionFor(targetLevel)
        val options = RegisterLevel.entries
            .map { entry.expressionFor(it) }
            .distinct()
            .shuffled(kotlin.random.Random(shuffleSeed))
        return RegisterQuizItem(entry.id, entry.concept, targetLevel, options, correct)
    }

    /** Ladders whose rungs genuinely differ (all three expressions distinct). */
    fun fullSpreadEntries(): List<RegisterLadderEntry> =
        entries.filter { e ->
            listOf(e.colloquial, e.neutral, e.formal).distinct().size == 3
        }
}
