package com.example

import com.example.data.curriculum.C1VisualModulesData
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Editorial regression guards for authored C1 grammar content. Automated
 * checks cannot certify German correctness, but they can prevent known,
 * previously-fixed false rules from being reintroduced.
 */
class GrammarContentIntegrityTest {

    @Test
    fun `beruhen auf is taught with dative not accusative`() {
        val falseClaim = "beruhen auf“ verlangt Akkusativ"
        C1VisualModulesData.modules.forEach { module ->
            module.slides.forEach { step ->
                assertFalse(
                    "Module ${module.id}: wrong rection claim in commonTrap",
                    step.commonTrap?.contains(falseClaim, ignoreCase = true) == true
                )
                step.checkpoint?.let { checkpoint ->
                    assertFalse(
                        "Module ${module.id}: wrong rection claim in feedback",
                        checkpoint.feedback.contains(falseClaim, ignoreCase = true)
                    )
                }
            }
        }
    }
}
