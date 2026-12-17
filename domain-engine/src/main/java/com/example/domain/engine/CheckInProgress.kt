package com.example.domain.engine

import java.io.File

/**
 * The C1-Check comparison (12 Dec 2026, owner wave 3: "a periodic C1 check so I see real progress").
 *
 * Every finished placement or check-in already adds one overall point to `level_history.tsv`. This adds the per-skill
 * estimates (Grammatik, Lesen, Hören) to `checkin_skills.tsv` and compares the newest check with the one before.
 *
 * Honest rule (same as the weekly recap): a change counts as measured only when it is larger than 1.28 x the combined
 * standard error of both checks (an 80 % band). Anything smaller is reported as "within the measurement's range", not as
 * progress or decline. Speaking and writing are not measured by the check and are said to be so.
 */
object CheckInProgress {
    private const val Z80 = 1.2816

    const val ASSESSED_REVISION = "controlled-tasks-v4"
    const val PRE_DICTATION_HOLD_COMPLETION_VERSION = "placement-completion-v2"
    internal const val COMPLETION_VERSION = "placement-completion-v3"

    fun coverageKey(result: PlacementEngine.PlacementResult): String? {
        val operations = result.cat?.skills.orEmpty().filter { it.answered > 0 }.sortedBy { it.skill.name }
        if (operations.isEmpty() || operations.any { it.skill == PlacementEngine.PlacementSkill.SPRECHEN }) return null
        val pillars = result.measuredPillars.sortedBy { it.pillar.id }
        return "$ASSESSED_REVISION:" + (operations.map { "${it.skill.name}=${it.answered}" } +
            pillars.map { "${it.pillar.id}=${it.answered}" }).joinToString(",")
    }

    /** Empty runs never affect history or when the next check is due. */
    fun recordMeasurement(dir: File, result: PlacementEngine.PlacementResult, timeMs: Long, completionId: String? = null): Boolean {
        val cat = result.cat?.takeIf { it.answered > 0 && it.theta.isFinite() && it.standardError.isFinite() } ?: return false
        val coverage = coverageKey(result) ?: return false
        LevelHistoryStore(dir).append(timeMs, cat.theta.toDouble(), cat.standardError.toDouble(), cat.band.labelDe, result.calibrated, completionId, coverage)
        CheckInSkillStore(dir).append(timeMs, cat.skills, completionId, ASSESSED_REVISION)
        return true
    }

    fun comparable(a: ProgressSeries.LevelMeasurement, b: ProgressSeries.LevelMeasurement): Boolean =
        !a.coverageKey.isNullOrBlank() && a.coverageKey == b.coverageKey

    enum class Change { UP, DOWN, WITHIN_NOISE }

    data class Delta(
        /** Skill name ([PlacementEngine.PlacementSkill.name]) or [OVERALL]. */
        val key: String,
        val labelDe: String,
        val beforeTheta: Double,
        val afterTheta: Double,
        val beforeBand: String,
        val afterBand: String,
        val change: Change
    ) {
        val diff: Double get() = afterTheta - beforeTheta
    }

    const val OVERALL = "OVERALL"

    fun change(beforeTheta: Double, beforeSe: Double, afterTheta: Double, afterSe: Double): Change {
        val combined = kotlin.math.sqrt(beforeSe * beforeSe + afterSe * afterSe)
        val d = afterTheta - beforeTheta
        return when {
            !d.isFinite() || !combined.isFinite() -> Change.WITHIN_NOISE
            d > Z80 * combined -> Change.UP
            d < -Z80 * combined -> Change.DOWN
            else -> Change.WITHIN_NOISE
        }
    }

    /** Newest overall level point against the one before; null with fewer than two points. */
    fun overall(history: List<ProgressSeries.LevelMeasurement>): Delta? {
        val sorted = history.sortedBy { it.timeMs }
        if (sorted.size < 2) return null
        val (a, b) = sorted[sorted.size - 2] to sorted.last()
        if (!comparable(a, b)) return null
        return Delta(
            OVERALL, "Bearbeitete Aufgaben", a.theta, b.theta, a.bandLabelDe, b.bandLabelDe,
            change(a.theta, a.standardError, b.theta, b.standardError)
        )
    }

    /** Per skill: the newest check that measured it against the check before that also measured it. */
    fun skills(rows: List<CheckInSkillStore.Row>, latestCheckTimeMs: Long? = null): List<Delta> =
        rows.filter { it.answered > 0 && it.revision == ASSESSED_REVISION && it.skill != "SPRECHEN" }.groupBy { it.skill }.mapNotNull { (skill, list) ->
            val s = list.sortedBy { it.timeMs }
            if (s.size < 2) return@mapNotNull null
            val (a, b) = s[s.size - 2] to s.last()
            if (latestCheckTimeMs != null && b.timeMs != latestCheckTimeMs) return@mapNotNull null
            Delta(
                skill, skillLabel(skill), a.theta, b.theta,
                PlacementCat.Band.forTheta(a.theta).labelDe, PlacementCat.Band.forTheta(b.theta).labelDe,
                change(a.theta, a.se, b.theta, b.se)
            )
        }.sortedBy { order.indexOf(it.key).let { i -> if (i < 0) order.size else i } }

    private val order = listOf("GRAMMATIK", "LESEN", "HOEREN")

    fun skillLabel(skill: String): String =
        PlacementEngine.PlacementSkill.entries.firstOrNull { it.name == skill }?.operationDe ?: skill

    /** One German line for a delta. Never promises C1; a small change is named as within the range. */
    fun sentence(d: Delta): String = when (d.change) {
        Change.UP -> "${d.labelDe}: messbar gestiegen (${d.beforeBand} → ${d.afterBand})."
        Change.DOWN -> "${d.labelDe}: messbar gesunken (${d.beforeBand} → ${d.afterBand}). Ein Check ist kurz; der nächste zeigt, ob es hält."
        Change.WITHIN_NOISE ->
            if (d.beforeBand == d.afterBand) "${d.labelDe}: gleich geblieben (${d.afterBand}), im Rahmen der Messgenauigkeit."
            else "${d.labelDe}: ${d.beforeBand} → ${d.afterBand}, aber noch im Rahmen der Messgenauigkeit, also kein sicherer Unterschied."
    }

    /** "B2.1 bis B2.2" for the 80 % band of an estimate, or the single band when it stays inside one. */
    fun bandSpan(theta: Double, se: Double): String {
        val (lo, hi) = CheckIn.bandRange(theta, if (se.isFinite()) se else 0.0)
        return if (lo == hi) lo.labelDe else "${lo.labelDe} bis ${hi.labelDe}"
    }

    /** One line: the range before and after (or only now, when there is nothing to compare). Ranges, never a single number. */
    fun rangeLine(label: String, before: Pair<Double, Double>?, after: Pair<Double, Double>): String {
        val now = bandSpan(after.first, after.second)
        return if (before == null) "$label: jetzt $now, noch kein Vergleich."
        else "$label: vorher ${bandSpan(before.first, before.second)}, jetzt $now."
    }

    /**
     * Before/after level ranges of the newest check (overall, then the skills that this very check measured). With only one
     * point the line says there is nothing to compare yet. Pure; empty without any history.
     */
    fun rangeLines(history: List<ProgressSeries.LevelMeasurement>, rows: List<CheckInSkillStore.Row>): List<String> {
        val out = ArrayList<String>()
        val h = history.sortedBy { it.timeMs }
        if (h.isNotEmpty()) {
            val b = h.last()
            val a = h.getOrNull(h.size - 2)?.takeIf { comparable(it, b) }
            out += rangeLine("Bearbeitete Aufgaben", a?.let { it.theta to it.standardError }, b.theta to b.standardError)
        }
        val measured = rows.filter { it.answered > 0 && it.revision == ASSESSED_REVISION && it.skill != "SPRECHEN" }
        val latest = h.lastOrNull()?.timeMs ?: measured.maxOfOrNull { it.timeMs }
        if (latest != null) {
            val bySkill = measured.groupBy { it.skill }
            order.forEach { skill ->
                val list = bySkill[skill]?.sortedBy { it.timeMs } ?: return@forEach
                val b = list.last()
                if (b.timeMs != latest) return@forEach
                val a = list.getOrNull(list.size - 2)
                out += rangeLine(skillLabel(skill), a?.let { it.theta to it.se }, b.theta to b.se)
            }
        }
        return out
    }

    const val RANGE_NOTE =
        "Die Spannen beschreiben die bearbeiteten Aufgaben mit etwa 80 % Sicherheit. Ein kurzer Check ist ungenau."

    const val NOT_MEASURED_NOTE =
        "Der Check bewertet einzelne Aufgabentypen. Er misst weder Aussprache noch freies Sprechen oder Schreiben."
}

/**
 * `progress/checkin_skills.tsv`: one line per measured skill of every finished placement or check-in,
 * `timeMs \t skill \t theta \t se \t answered`. Append-only, in the backup with the rest of `progress/`.
 */
class CheckInSkillStore(private val dir: File) {
    data class Row(val timeMs: Long, val skill: String, val theta: Double, val se: Double, val answered: Int, val revision: String? = null)

    private val file get() = File(dir, FILE_NAME)

    fun append(timeMs: Long, skills: List<PlacementCat.SkillEstimate>, completionId: String? = null, revision: String? = null) {
        val measured = skills.filter { it.answered > 0 && it.theta.isFinite() && it.se.isFinite() }
        if (measured.isEmpty()) return
        synchronized(lock) {
            runCatching {
                val recorded = if (completionId == null || !file.exists()) emptySet() else file.useLines { lines ->
                    lines.map { it.split('\t') }.filter { it.getOrNull(5) == completionId }
                        .mapNotNull { it.getOrNull(1) }.toSet()
                }
                val lines = measured.filter { it.skill.name !in recorded }.joinToString("") {
                    "$timeMs\t${it.skill.name}\t${it.theta}\t${it.se}\t${it.answered}" +
                        (if (completionId != null || revision != null) "\t${completionId.orEmpty()}" else "") +
                        (revision?.let { "\t$it" } ?: "") + "\n"
                }
                if (lines.isNotEmpty()) {
                    dir.mkdirs()
                    file.appendText(lines)
                }
            }
        }
    }

    fun load(): List<Row> = synchronized(lock) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<Row>()
            file.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size !in 5..7) return@mapNotNull null
                Row(
                    p[0].toLongOrNull() ?: return@mapNotNull null,
                    p[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                    p[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null,
                    p[3].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null,
                    p[4].toIntOrNull() ?: return@mapNotNull null,
                    p.getOrNull(6)?.takeIf { it.isNotBlank() }
                )
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val FILE_NAME = "checkin_skills.tsv"
        private val lock = Any()
    }
}
