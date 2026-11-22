package com.example.domain.engine

import java.util.Locale

/**
 * Repetitive exercise structure detection (doc 1 §9 P2).
 *
 * ContentGate catches exact duplicates; this catches the subtler failure:
 * generated exercises that are textually different but structurally the
 * same task over and over (same opening imperative, same two-part shape).
 * The skeleton is a deterministic, explainable fingerprint - head verb,
 * task shape, question form, length bucket - so a flag always comes with
 * the evidence of WHICH shape dominates. Below the minimum window the
 * report honestly says there is not enough data instead of guessing.
 */
data class ExerciseStructureReport(
    val analyzedCount: Int,
    /** The most common skeleton, or null below the minimum window. */
    val dominantSkeleton: String?,
    /** Share of instructions carrying the dominant skeleton (0 below window). */
    val dominantShare: Float,
    val isRepetitive: Boolean,
    /** One real instruction carrying the dominant skeleton, as evidence. */
    val sampleInstructionDe: String?,
    val noteDe: String,
)

class ExerciseStructureAnalyzer(
    private val minimumWindow: Int = 6,
    private val repetitiveThreshold: Float = 0.5f,
) {
    init {
        require(minimumWindow >= 3) { "A structure window needs at least three items." }
        require(repetitiveThreshold in 0f..1f) { "Threshold must stay a fraction." }
    }

    /**
     * Structural fingerprint: head verb, whether the task chains a second
     * step, question vs imperative, and a coarse length bucket. Words are
     * NOT part of the skeleton beyond the head verb - that is what makes it
     * structural rather than textual.
     */
    fun skeletonOf(instructionDe: String): String {
        val tokens = instructionDe.trim()
            .lowercase(Locale.GERMANY)
            .split(Regex("[^\\p{L}\\p{M}]+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return "leer"
        val head = tokens.first()
        val chained = tokens.any { it in CHAIN_MARKERS }
        val question = instructionDe.trim().endsWith("?")
        val lengthBucket = tokens.size / 10
        return buildString {
            append(head)
            append(if (chained) "|kette" else "|einfach")
            append(if (question) "|frage" else "|auftrag")
            append("|l").append(lengthBucket)
        }
    }

    fun analyze(instructions: List<String>): ExerciseStructureReport {
        val usable = instructions.filter { it.isNotBlank() }
        if (usable.size < minimumWindow) {
            return ExerciseStructureReport(
                analyzedCount = usable.size,
                dominantSkeleton = null,
                dominantShare = 0f,
                isRepetitive = false,
                sampleInstructionDe = null,
                noteDe = "Zu wenige Übungen für eine Strukturprüfung " +
                    "(${usable.size} von mindestens $minimumWindow)."
            )
        }
        val grouped = usable.groupBy(::skeletonOf)
        val (dominant, group) = grouped.maxBy { it.value.size }
        val share = group.size.toFloat() / usable.size
        val repetitive = share >= repetitiveThreshold
        return ExerciseStructureReport(
            analyzedCount = usable.size,
            dominantSkeleton = dominant,
            dominantShare = share,
            isRepetitive = repetitive,
            sampleInstructionDe = group.first(),
            noteDe = if (repetitive) {
                "Übungsstruktur wiederholt sich: ${(share * 100).toInt()} % der letzten " +
                    "${usable.size} Übungen folgen demselben Muster ($dominant)."
            } else {
                "Übungsstrukturen sind ausreichend variiert."
            }
        )
    }

    private companion object {
        val CHAIN_MARKERS = setOf("danach", "anschließend", "anschliessend", "daraufhin")
    }
}
