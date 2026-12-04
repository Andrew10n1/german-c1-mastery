package com.example.domain.engine

import com.example.audio.GermanPhonemeCategory

/**
 * Closes the pronunciation loop (item 3): collects the words whose phonemes came
 * back weak from the shadowing analyzer and turns them into first-class drill
 * items. Each weak word keeps its phoneme target and the coaching tip, so the
 * next session can drill the *sound*, not just repeat the sentence.
 */
data class PronunciationDrillItem(
    val word: String,
    val ipaSymbol: String,
    val targetPhonemeSpan: String,
    val category: GermanPhonemeCategory,
    val tipDe: String,
    val weakestScorePercent: Int,
    val attempts: Int,
    val lastPracticedAtMs: Long
)

object PronunciationDrillEngine {

    private const val DRILL_THRESHOLD_PERCENT = 80
    private const val MAX_ACTIVE_DRILLS = 12

    /** Extracts drill items from one shadowing result; keeps the worst score per word. */
    fun fromWordFeedback(
        wordFeedback: List<com.example.audio.PhonemeWordFeedback>,
        existing: List<PronunciationDrillItem>,
        nowMs: Long
    ): List<PronunciationDrillItem> {
        val byWord = existing.associateBy { it.word }.toMutableMap()
        for (fb in wordFeedback) {
            val score = fb.scorePercent ?: continue
            if (score >= DRILL_THRESHOLD_PERCENT) continue
            val prior = byWord[fb.word]
            byWord[fb.word] = PronunciationDrillItem(
                word = fb.word,
                ipaSymbol = fb.ipaSymbol,
                targetPhonemeSpan = fb.targetPhonemeSpan,
                category = fb.category,
                tipDe = fb.tipDe,
                weakestScorePercent = minOf(score, prior?.weakestScorePercent ?: score),
                attempts = (prior?.attempts ?: 0) + 1,
                lastPracticedAtMs = nowMs
            )
        }
        return byWord.values
            .sortedBy { it.weakestScorePercent }
            .take(MAX_ACTIVE_DRILLS)
    }

    /** Weak words ranked for the next session: weakest and least-recently practiced first. */
    fun nextDrillQueue(active: List<PronunciationDrillItem>): List<PronunciationDrillItem> =
        active.sortedWith(
            compareBy({ it.weakestScorePercent }, { it.lastPracticedAtMs })
        )

    /** A word leaves the drill list only after a confirmed strong attempt. */
    fun markMastered(active: List<PronunciationDrillItem>, word: String, scorePercent: Int): List<PronunciationDrillItem> {
        if (scorePercent < DRILL_THRESHOLD_PERCENT) return active
        return active.filterNot { it.word == word }
    }

    /** UI summary for the Sprech screen: what to practice and why. */
    fun coachingSummary(active: List<PronunciationDrillItem>): String? {
        if (active.isEmpty()) return null
        val top = active.first()
        return "Fokuswort: „${top.word}“ [${top.ipaSymbol.trim().removePrefix("[").removeSuffix("]")}] — ${top.tipDe}"
    }

    /** Lightweight carrier so the engine stays testable without android deps beyond enums. */
    /**
     * Targeted sound catalog (§ pronunciation depth): drills exist from the first
     * session, before any shadowing feedback has arrived. Each entry trains one
     * notoriously difficult German sound with real minimal-pair or contrast words.
     */
    data class CatalogDrill(
        val word: String,
        val ipaSymbol: String,
        val targetPhonemeSpan: String,
        val category: GermanPhonemeCategory,
        val tipDe: String,
    )

    val phonemeCatalog: List<CatalogDrill> = listOf(
        CatalogDrill("über", "[yː]", "ü", GermanPhonemeCategory.UMLAUT_ROUNDING, "Lippen eng rund wie bei ‚u‘, Zunge aber weit vorn wie bei ‚i‘."),
        CatalogDrill("Türen", "[yː]", "ü", GermanPhonemeCategory.UMLAUT_ROUNDING, "Halte das [yː] lang; nicht zu ‚Tu-ren‘ absinken lassen."),
        CatalogDrill("möchten", "[œ]", "ö", GermanPhonemeCategory.UMLAUT_ROUNDING, "Kurzes offenes ö: Mund wie bei ‚o‘ runden, Zunge wie bei ‚e‘."),
        CatalogDrill("Brötchen", "[øː]", "ö", GermanPhonemeCategory.UMLAUT_ROUNDING, "Langes geschlossenes [øː] im ersten Wortteil, dann weiches [ç]."),
        CatalogDrill("müde", "[yː]", "ü", GermanPhonemeCategory.UMLAUT_ROUNDING, "Erste Silbe lang und gerundet; Endung ‚-de‘ kurz und unbetont."),
        CatalogDrill("ich", "[ç]", "ich", GermanPhonemeCategory.ICH_ACH_CH, "Weiches [ç] wie ein leises ‚h‘ mit Zungenrücken – kein ‚isch‘."),
        CatalogDrill("sprechen", "[ç]", "ch", GermanPhonemeCategory.ICH_ACH_CH, "Nach ‚e‘ weiches [ç]; das Wort beginnt trotzdem mit [ʃp]."),
        CatalogDrill("Buch", "[x]", "ch", GermanPhonemeCategory.ICH_ACH_CH, "Nach ‚u‘ hinteres, raues [x] – nicht weich wie in ‚ich‘."),
        CatalogDrill("rot", "[ʁ]", "r", GermanPhonemeCategory.UVULAR_R_VOCALIC, "Anlaut-R weich am Gaumenzäpfchen reiben, nicht mit der Zungenspitze rollen."),
        CatalogDrill("besser", "[ɐ]", "-er", GermanPhonemeCategory.UVULAR_R_VOCALIC, "Endung ‚-er‘ als kurzes dumpfes [ɐ] ausklingen lassen."),
        CatalogDrill("Sport", "[ʃp]", "sp", GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS, "Wortanfang ‚sp-‘ als ‚schp‘ sprechen."),
        CatalogDrill("Stadt", "[ʃt]", "st", GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS, "Wortanfang ‚st-‘ als ‚scht‘; End-‚d‘ hart als [t]."),
        CatalogDrill("verstehen", "[eː]", "eh", GermanPhonemeCategory.ICH_ACH_CH, "Vorsilbe ‚ver-‘ kurz und unbetont; das lange ‚-eh-‘ klar halten."),
        CatalogDrill("wichtig", "[ç]", "-igt", GermanPhonemeCategory.ICH_ACH_CH, "Endung ‚-igt‘ mit weichem [ç] und hartem [t] abschließen – nicht ‚wisch-tisch‘."),
    )

    /** Catalog entries as starter drills so the drill queue is never empty on a fresh install. */
    fun catalogDrills(nowMs: Long, extra: List<CatalogDrill> = emptyList()): List<PronunciationDrillItem> =
        (phonemeCatalog + extra.filterNot { e -> phonemeCatalog.any { it.word == e.word } }.distinctBy { it.word }).map {
        PronunciationDrillItem(
            word = it.word,
            ipaSymbol = it.ipaSymbol,
            targetPhonemeSpan = it.targetPhonemeSpan,
            category = it.category,
            tipDe = it.tipDe,
            weakestScorePercent = DRILL_THRESHOLD_PERCENT - 10,
            attempts = 0,
            lastPracticedAtMs = nowMs
        )
    }.sortedBy { it.word }

    /** Merges catalog seeds into an existing drill list without overwriting real evidence:
     *  a word that has already been practiced (attempts > 0) or was mastered keeps its state. */
    fun mergeCatalog(active: List<PronunciationDrillItem>, nowMs: Long, extra: List<CatalogDrill> = emptyList()): List<PronunciationDrillItem> {
        val existing = active.map { it.word }.toSet()
        val seeds = catalogDrills(nowMs, extra).filterNot { it.word in existing }
        return (active + seeds)
            .sortedBy { it.weakestScorePercent }
            .take(MAX_ACTIVE_DRILLS)
    }

    /** Starter queue from catalog plus bank: round-robin across categories, capped at [MAX_ACTIVE_DRILLS],
     *  so a fresh install practises every sound instead of the first 12 words alphabetically. */
    fun seedQueue(nowMs: Long, extra: List<CatalogDrill> = emptyList()): List<PronunciationDrillItem> {
        val groups = catalogDrills(nowMs, extra).groupBy { it.category }.values.map { it.toMutableList() }
        val out = mutableListOf<PronunciationDrillItem>()
        while (out.size < MAX_ACTIVE_DRILLS && groups.any { it.isNotEmpty() }) {
            for (g in groups) if (g.isNotEmpty() && out.size < MAX_ACTIVE_DRILLS) out += g.removeAt(0)
        }
        return out
    }
}
