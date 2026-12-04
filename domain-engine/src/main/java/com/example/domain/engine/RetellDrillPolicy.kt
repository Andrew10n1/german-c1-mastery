package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain

/**
 * 4/3/2 repeat-retell drill (owner-approved teaching fix, 4 Dec 2026, Instinct;
 * learning-lane evidence): retell the same content three times with shrinking
 * time - 4 minutes, then 3, then 2. Fluency through repetition under time
 * pressure, not through new material.
 *
 * Pure builder: one prompt that carries all three rounds in its instruction.
 */
object RetellDrillPolicy {

    val ROUND_MINUTES = listOf(4, 3, 2)

    fun drillPrompt(
        sourceTitle: String,
        stimulusDe: String,
        promptIndex: Int,
        idSuffix: String
    ): AdaptiveProductionPrompt = AdaptiveProductionPrompt(
        promptId = "retell_$idSuffix",
        promptIndex = promptIndex,
        skill = C1SkillDomain.SPEAKING,
        titleDe = "4/3/2 Nacherzählen: $sourceTitle",
        contextDe = stimulusDe.take(600),
        instructionDe = "Erzähle den Inhalt dreimal in eigenen Worten: zuerst in " +
            "${ROUND_MINUTES[0]} Minuten, dann in ${ROUND_MINUTES[1]}, dann in ${ROUND_MINUTES[2]}. " +
            "Nimm dich in jeder Runde auf. Jede Runde wird kürzer, also konzentriere dich auf das Wichtigste.",
        targetObjectiveDe = "Flüssiges, strukturiertes Nacherzählen unter steigendem Zeitdruck.",
        sourceResourceTitle = sourceTitle
    )
}
