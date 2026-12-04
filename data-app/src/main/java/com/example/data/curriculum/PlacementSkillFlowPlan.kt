package com.example.data.curriculum

import com.example.domain.engine.PlacementSkill
import kotlin.random.Random

/** Picks the questions of the per-skill placement (4 Dec 2026, Instinct): one objective item per tier
 *  and skill, one can-do statement per tier for Sprechen and Schreiben, options shuffled per item. */
object PlacementSkillFlowPlan {
    data class Question(val item: PlacementSkillBankLoader.SkillItem, val shuffledOptions: List<String>, val correctShuffledIndex: Int)

    data class Plan(val questions: List<Question>, val canDo: List<PlacementSkillBankLoader.CanDoStatement>)

    /** HOEREN items are kept when they carry a transcriptDe and [ttsAvailable], or when [audioPlayable] accepts their audioUnitId; with none, Hören stays "offen". */
    fun build(bank: PlacementSkillBankLoader.Bank, seed: Long, audioPlayable: (String) -> Boolean = { false }, ttsAvailable: Boolean = false): Plan {
        val skills = listOf(PlacementSkill.LESEN, PlacementSkill.HOEREN)
        val questions = skills.flatMap { skill ->
            bank.items.filter { it.skill == skill && (skill != PlacementSkill.HOEREN || (ttsAvailable && it.transcriptDe != null) || (it.audioUnitId != null && audioPlayable(it.audioUnitId!!))) }.groupBy { it.difficultyTier }.toSortedMap().values.map { tierItems ->
                val item = tierItems.minBy { it.id }
                val rnd = Random(seed xor item.id.hashCode().toLong())
                val order = item.options.indices.shuffled(rnd)
                Question(item, order.map { item.options[it] }, order.indexOf(item.correctIndex))
            }
        }
        val canDo = listOf(PlacementSkill.SPRECHEN, PlacementSkill.SCHREIBEN).flatMap { skill ->
            bank.canDo.filter { it.skill == skill }.groupBy { it.tier }.toSortedMap().values.map { it.minBy { s -> s.id } }
        }
        return Plan(questions, canDo)
    }
}
