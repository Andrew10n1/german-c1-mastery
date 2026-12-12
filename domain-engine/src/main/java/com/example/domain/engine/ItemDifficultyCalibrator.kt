package com.example.domain.engine

import com.example.domain.model.C1QuizItem
import java.io.File
import kotlin.math.roundToInt

/**
 * Exercise difficulty measured from the learner's own answers (12 Dec 2026, engine wave 2).
 *
 * Every quiz item carries a hand-set tier (1..4). Single items are answered too rarely by one learner to calibrate one by
 * one, so items are grouped by pillar, source family (real cloze per host, learner-targeted AI, other) and hand tier.
 * Each answer moves the group's offset Elo-style: answered right more often than the model expected means the group is
 * easier than its tier says, and the reverse. Once a group has [MIN_ANSWERS] answers, its items are served with the
 * measured tier, so probe selection (Fisher information) and the mastery update both use measured difficulty.
 * Pure logic plus a small file store in `filesDir/fsrs` (covered by backup and "Alle Lerndaten löschen").
 */
object ItemDifficultyCalibrator {
    const val MIN_ANSWERS = 8
    /** Offsets are in tier units and never move a group more than this far from its hand tier. */
    const val MAX_OFFSET = 1.5f
    private const val K_START = 0.6f
    private const val K_FLOOR = 0.05f

    data class GroupState(val answers: Int, val offset: Float)

    fun groupKey(item: C1QuizItem): String {
        val family = when {
            RealProbeRotation.isRealSourced(item) ->
                "real:" + (item.sourceResourceUrl ?: "").substringAfter("://").substringBefore('/')
            item.isAiGenerated -> "ai"
            else -> "other"
        }
        return "${item.pillar.name}|$family|t${handTier(item)}"
    }

    fun handTier(item: C1QuizItem): Int = (item.handDifficulty ?: item.difficulty).coerceIn(1, 4)

    /** One answer. [expectedCorrect] is the model's probability of a correct answer before it was given. */
    fun update(prev: GroupState?, expectedCorrect: Float, correct: Boolean): GroupState {
        val n = prev?.answers ?: 0
        val k = (K_START / kotlin.math.sqrt(n + 1f)).coerceAtLeast(K_FLOOR)
        val observed = if (correct) 1f else 0f
        // More right than expected -> easier -> negative offset.
        val offset = ((prev?.offset ?: 0f) + k * (expectedCorrect - observed)).coerceIn(-MAX_OFFSET, MAX_OFFSET)
        return GroupState(n + 1, offset)
    }

    /** The tier to serve [item] at: its hand tier, or the measured one once its group has enough answers. */
    fun calibratedTier(item: C1QuizItem, groups: Map<String, GroupState>): Int {
        val hand = handTier(item)
        val g = groups[groupKey(item)] ?: return hand
        if (g.answers < MIN_ANSWERS) return hand
        return (hand + g.offset).roundToInt().coerceIn(1, 4)
    }

    fun apply(items: List<C1QuizItem>, groups: Map<String, GroupState>): List<C1QuizItem> =
        if (groups.isEmpty()) items else items.map { item ->
            val tier = calibratedTier(item, groups)
            if (tier == item.difficulty) item else item.copy(difficulty = tier, handDifficulty = handTier(item))
        }
}

/** File-backed group states: `item_difficulty.tsv` (key, answers, offset). Thread-safe per directory. */
class ItemDifficultyStore(private val dir: File) {
    private val file get() = File(dir, "item_difficulty.tsv")
    private val lock: Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }

    fun load(): Map<String, ItemDifficultyCalibrator.GroupState> = synchronized(lock) {
        if (!file.exists()) return emptyMap()
        file.readLines().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 3) return@mapNotNull null
            val n = p[1].toIntOrNull() ?: return@mapNotNull null
            val o = p[2].toFloatOrNull()?.takeUnless { it.isNaN() } ?: return@mapNotNull null
            p[0] to ItemDifficultyCalibrator.GroupState(n, o)
        }.toMap()
    }

    /** Records one answer for the group [itemKey] ([ItemDifficultyCalibrator.groupKey]). */
    fun record(itemKey: String, expectedCorrect: Float, correct: Boolean) { synchronized(lock) {
        val all = load().toMutableMap()
        all[itemKey] = ItemDifficultyCalibrator.update(all[itemKey], expectedCorrect, correct)
        dir.mkdirs()
        val tmp = File(dir, "item_difficulty.tsv.tmp")
        tmp.writeText(all.entries.joinToString("\n", postfix = "\n") { (k, v) -> "${k.replace('\t', ' ')}\t${v.answers}\t${v.offset}" })
        if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
    } }

    private companion object { val locks = HashMap<String, Any>() }
}
