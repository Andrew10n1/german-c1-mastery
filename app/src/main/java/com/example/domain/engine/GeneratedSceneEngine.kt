package com.example.domain.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deterministic generated-scene specs (audit gap 3 + 5): every unit/passage/mission gets a
 * unique drawn scene derived from its content id — no external image assets needed, so the
 * visual vocabulary scales with the curriculum instead of the asset folder. Renderers
 * (Canvas) turn the spec into layered shapes; the same id always yields the same scene,
 * which is what makes a scene *recallable*.
 */
data class GeneratedSceneSpec(
    val contentId: String,
    val seed: Int,
    val horizonY: Float,
    val paletteIndex: Int,
    val composition: SceneComposition,
    val elementCount: Int
)

enum class SceneComposition { CITYSCAPE, LANDSCAPE, INTERIOR, ABSTRACT_RHYTHM }

object GeneratedSceneEngine {

    private val paletteShifts = listOf(0.55f, 0.65f, 0.75f, 0.85f)

    fun sceneFor(contentId: String): GeneratedSceneSpec {
        val seed = abs(contentId.hashCode())
        val rnd = kotlin.random.Random(seed)
        return GeneratedSceneSpec(
            contentId = contentId,
            seed = seed,
            horizonY = 0.42f + rnd.nextFloat() * 0.22f,
            paletteIndex = rnd.nextInt(paletteShifts.size),
            composition = SceneComposition.entries[rnd.nextInt(SceneComposition.entries.size)],
            elementCount = 4 + rnd.nextInt(5)
        )
    }

    /** Normalized silhouette points for the scene's foreground, in 0..1 space. */
    fun foregroundPath(spec: GeneratedSceneSpec): List<Pair<Float, Float>> {
        val rnd = kotlin.random.Random(spec.seed + 1)
        val points = mutableListOf<Pair<Float, Float>>()
        val count = spec.elementCount
        for (i in 0..count) {
            val x = i / count.toFloat()
            val y = when (spec.composition) {
                SceneComposition.CITYSCAPE -> spec.horizonY - rnd.nextFloat() * 0.25f
                SceneComposition.LANDSCAPE -> spec.horizonY + sin(i * 0.9 + spec.seed % 7).toFloat() * 0.06f
                SceneComposition.INTERIOR -> spec.horizonY + rnd.nextFloat() * 0.08f
                SceneComposition.ABSTRACT_RHYTHM -> 0.5f + cos(i * 1.3 + spec.seed % 5).toFloat() * 0.22f
            }
            points.add(x to y.coerceIn(0.08f, 0.92f))
        }
        return points
    }

    /** Accent alpha for the scene's Antique Gold light source, deterministic per id. (29 Nov 2026: was "lime" — corrected to the shipped Antique Gold accent #D2A452; comment only.) */
    fun accentAlpha(spec: GeneratedSceneSpec): Float = paletteShifts[spec.paletteIndex]
}
