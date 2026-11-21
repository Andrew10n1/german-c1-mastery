package com.example

import com.example.domain.engine.C1AssessmentComparison
import com.example.domain.engine.C1AssessmentRubric
import com.example.domain.engine.HumanC1RatingCsv
import com.example.domain.engine.WritingFeedbackTaxonomy
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class C1AssessmentRubricTest {
    @Test
    fun `human rating loader and comparison report compute synthetic correlation and MAE`() {
        val header = "sample_id,rater_id,task_achievement,interaction,coherence,lexical_range,grammar,fluency,pronunciation,overall"
        val ratings = HumanC1RatingCsv.load(
            listOf(
                header,
                "sample-1,\"Rater, One\",60,60,60,60,60,60,60,60",
                "sample-2,rater-2,70,70,70,70,70,70,70,70",
                "sample-3,rater-3,80,80,80,80,80,80,80,80"
            ).joinToString("\n")
        )
        val report = C1AssessmentComparison.compare(
            modelScores = mapOf("sample-1" to 60, "sample-2" to 70, "sample-3" to 80),
            humanRatings = ratings
        )

        assertEquals(3, report.pairedSampleCount)
        assertEquals(1.0, report.pearsonCorrelation!!, 0.0001)
        assertEquals(0.0, report.meanAbsoluteError, 0.0001)
        assertEquals(C1AssessmentRubric.VERSION, "c1-assessment-rubric-v1")
    }

    @Test
    fun `loader rejects out of range scores and comparison reports undefined correlation for one pair`() {
        val header = "sample_id,rater_id,task_achievement,interaction,coherence,lexical_range,grammar,fluency,pronunciation,overall"
        val invalid = "$header\nsample-1,rater-1,101,60,60,60,60,60,60,60"
        assertTrue(runCatching { HumanC1RatingCsv.load(invalid) }.isFailure)

        val row = HumanC1RatingCsv.load(
            "$header\nsample-1,rater-1,60,60,60,60,60,60,60,62"
        ).single()
        val report = C1AssessmentComparison.compare(mapOf("sample-1" to 60), listOf(row))
        assertEquals(1, report.pairedSampleCount)
        assertEquals(2.0, report.meanAbsoluteError, 0.0001)
        assertEquals(null, report.pearsonCorrelation)
    }

    @Test
    fun `a valid writing alternative cannot be labeled as an error`() {
        WritingFeedbackTaxonomy.validate(
            WritingOriginalValidity.VALID,
            WritingFeedbackCategory.IMPROVEMENT
        )
        assertTrue(
            runCatching {
                WritingFeedbackTaxonomy.validate(
                    WritingOriginalValidity.VALID,
                    WritingFeedbackCategory.ERROR
                )
            }.isFailure
        )
        assertTrue(
            runCatching {
                WritingFeedbackTaxonomy.validate(
                    WritingOriginalValidity.UNCERTAIN,
                    WritingFeedbackCategory.ERROR
                )
            }.isFailure
        )
    }
}
