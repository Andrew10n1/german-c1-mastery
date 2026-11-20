package com.example

import org.junit.Assert.*
import org.junit.Test
import com.example.domain.engine.AutomaticityClassification
import com.example.domain.engine.PsychometricMathEngine

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun tier_probabilities_remain_ordered_at_same_mastery() {
    val probabilities = (1..4).map {
      PsychometricMathEngine.probabilityAtMastery(65f, it)
    }
    assertTrue(probabilities.zipWithNext().all { (left, right) -> left > right })
  }

  @Test
  fun difficulty_probability_is_continuous_across_tier_boundaries() {
    for (boundary in 2..4) {
      val edge = boundary.toFloat()
      val left = PsychometricMathEngine.probabilityAtDifficulty(65f, edge - 0.0001f)
      val at = PsychometricMathEngine.probabilityAtDifficulty(65f, edge)
      val right = PsychometricMathEngine.probabilityAtDifficulty(65f, edge + 0.0001f)
      assertTrue(kotlin.math.abs(left - at) < 0.001f)
      assertTrue(kotlin.math.abs(right - at) < 0.001f)
    }
  }

  @Test
  fun response_time_labels_follow_item_difficulty() {
    assertEquals(
      AutomaticityClassification.FAST_CORRECT_RESPONSE,
      PsychometricMathEngine.classifyAutomaticity(true, 4_500L, 1)
    )
    assertEquals(
      AutomaticityClassification.LONG_RESPONSE_TIME,
      PsychometricMathEngine.classifyAutomaticity(true, 12_500L, 2)
    )
  }

  @Test
  fun longitudinal_correct_responses_reduce_uncertainty_without_activity_credit() {
    var mastery = 50f
    var sigma = 22f
    repeat(8) {
      val update = PsychometricMathEngine.computeBayesian3PlUpdate(
        priorMastery = mastery,
        priorSigma = sigma,
        currentTier = 2,
        recentStreak = it,
        itemDifficulty = 2,
        isAiSurgical = false,
        isCorrect = true,
        responseTimeMs = 4_800L
      )
      mastery = update.updatedMastery
      sigma = update.updatedSigma
    }
    assertTrue("Repeated demonstrated evidence should improve mastery", mastery > 50f)
    assertTrue("Repeated demonstrated evidence should reduce uncertainty", sigma < 22f)
  }
}
