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
        return Delta(
            OVERALL, "Gesamt", a.theta, b.theta, a.bandLabelDe, b.bandLabelDe,
            change(a.theta, a.standardError, b.theta, b.standardError)
        )
    }

    /** Per skill: the newest check that measured it against the check before that also measured it. */
    fun skills(rows: List<CheckInSkillStore.Row>): List<Delta> =
        rows.filter { it.answered > 0 }.groupBy { it.skill }.mapNotNull { (skill, list) ->
            val s = list.sortedBy { it.timeMs }
            if (s.size < 2) return@mapNotNull null
            val (a, b) = s[s.size - 2] to s.last()
            Delta(
                skill, skillLabel(skill), a.theta, b.theta,
                PlacementCat.Band.forTheta(a.theta).labelDe, PlacementCat.Band.forTheta(b.theta).labelDe,
                change(a.theta, a.se, b.theta, b.se)
            )
        }.sortedBy { order.indexOf(it.key).let { i -> if (i < 0) order.size else i } }

    private val order = listOf("GRAMMATIK", "LESEN", "HOEREN")

    fun skillLabel(skill: String): String =
        PlacementEngine.PlacementSkill.entries.firstOrNull { it.name == skill }?.labelDe ?: skill

    /** One German line for a delta. Never promises C1; a small change is named as within the range. */
    fun sentence(d: Delta): String = when (d.change) {
        Change.UP -> "${d.labelDe}: messbar gestiegen (${d.beforeBand} → ${d.afterBand})."
        Change.DOWN -> "${d.labelDe}: messbar gesunken (${d.beforeBand} → ${d.afterBand}). Ein Check ist kurz; der nächste zeigt, ob es hält."
        Change.WITHIN_NOISE ->
            if (d.beforeBand == d.afterBand) "${d.labelDe}: gleich geblieben (${d.afterBand}), im Rahmen der Messgenauigkeit."
            else "${d.labelDe}: ${d.beforeBand} → ${d.afterBand}, aber noch im Rahmen der Messgenauigkeit, also kein sicherer Unterschied."
    }

    const val NOT_MEASURED_NOTE =
        "Sprechen und Schreiben misst der Check nicht. Wie sie sich entwickeln, zeigen deine Übungen unter Fortschritt."
}

/**
 * `progress/checkin_skills.tsv`: one line per measured skill of every finished placement or check-in,
 * `timeMs \t skill \t theta \t se \t answered`. Append-only, in the backup with the rest of `progress/`.
 */
class CheckInSkillStore(private val dir: File) {
    data class Row(val timeMs: Long, val skill: String, val theta: Double, val se: Double, val answered: Int)

    private val file get() = File(dir, FILE_NAME)

    fun append(timeMs: Long, skills: List<PlacementCat.SkillEstimate>) {
        val lines = skills.filter { it.answered > 0 && it.theta.isFinite() && it.se.isFinite() }
            .joinToString("") { "$timeMs\t${it.skill.name}\t${it.theta}\t${it.se}\t${it.answered}\n" }
        if (lines.isEmpty()) return
        synchronized(lock) {
            runCatching {
                dir.mkdirs()
                file.appendText(lines)
            }
        }
    }

    fun load(): List<Row> = synchronized(lock) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<Row>()
            file.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size != 5) return@mapNotNull null
                Row(
                    p[0].toLongOrNull() ?: return@mapNotNull null,
                    p[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                    p[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null,
                    p[3].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null,
                    p[4].toIntOrNull() ?: return@mapNotNull null
                )
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val FILE_NAME = "checkin_skills.tsv"
        private val lock = Any()
    }
}
