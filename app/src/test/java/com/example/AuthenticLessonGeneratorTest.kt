package com.example

import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.ReviewedAuthenticLessonGenerator
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.AuthenticLessonEngine
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticLessonGeneratorTest {
    private fun payload() = JSONObject().put("stages", JSONArray((0..6).map { index ->
        JSONObject().put("ordinal", index).put("titleDe", "Aufgabe $index")
            .put("contextDe", "Ein eigener kurzer Lernkontext.")
            .put("instructionDe", "Begründen Sie Position $index mit einem Beispiel.")
            .put("objectiveDe", "Eine differenzierte Position vertreten.")
    })).toString()

    @Test fun assemblyIncludesIndependentReview() = runBlocking {
        var calls = 0
        val generator = ReviewedAuthenticLessonGenerator(AdaptiveGeminiJsonClient {
            calls++
            if (calls == 1) payload() else """{"approved":true,"issues":[]}"""
        })
        val mission = C1CurriculumRepository().getAuthenticListeningMissions().first {
            AuthenticLessonEngine.eligibleMissions(listOf(it)).isNotEmpty()
        }
        val result = generator.generate(mission, "Testprofil")
        assertTrue(result.isSuccess)
        assertEquals(2, calls)
        assertEquals(setOf("0", "1", "2", "3", "4", "5", "6"), result.getOrThrow().keys)
    }

    @Test fun rejectedReviewDoesNotPublishTasks() = runBlocking {
        var calls = 0
        val generator = ReviewedAuthenticLessonGenerator(AdaptiveGeminiJsonClient {
            calls++
            if (calls == 1) payload() else """{"approved":false,"issues":["unsupported"]}"""
        })
        val mission = C1CurriculumRepository().getAuthenticListeningMissions().first()
        assertTrue(generator.generate(mission, "Testprofil").isFailure)
        assertEquals(2, calls)
    }

    @Test fun missingOrDuplicateOrdinalsAreRejected() = runBlocking {
        val generator = ReviewedAuthenticLessonGenerator(AdaptiveGeminiJsonClient { """{"stages":[]}""" })
        val mission = C1CurriculumRepository().getAuthenticListeningMissions().first()
        assertTrue(generator.generate(mission, "Testprofil").isFailure)
    }
}
