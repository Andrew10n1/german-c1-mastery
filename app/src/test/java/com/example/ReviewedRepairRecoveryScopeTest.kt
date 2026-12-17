package com.example

import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.ReviewedDailyRepair
import com.example.domain.engine.SessionLength
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewedRepairRecoveryScopeTest {
    private val first = "reviewed_repair_" + "a".repeat(64)
    private val last = "reviewed_repair_" + "b".repeat(64)
    private val beatId = ReviewedDailyRepair.BEAT_PREFIX + first
    private val stored = SessionResumePlanner.StoredProgress(20_804L, "earlier|$beatId|next", setOf("earlier"))
    private val live = listOf(DailySessionBeat(id = "next", sectorNumber = 1,
        beatType = DailyBeatType.ADAPTIVE_PROBE_BURST, title = "Fixture", controllerReason = "Fixture",
        estimatedMinutes = 1, targetPillar = C1Pillar.RHETORIK, evPerMinute = 0f))
    private val scope = JSONObject(mapOf("dayKey" to "2026-12-17", "stintOffset" to 2, "sessionLengthId" to "standard",
        "beatId" to beatId))
    private val receipt = LearningObservationEntity(
        observationId = last, sessionId = null, taskType = ReviewedDailyRepair.OBSERVATION_TYPE,
        itemVersion = "MEETING_REGISTER:fixture-v1", pillarId = null, scorePercent = 0, dimensionsJson = "{}",
        rawEvidenceJson = JSONObject(mapOf("itemId" to "fixture-final", "selectedIndex" to 1,
            "lastInBurst" to true, "remediationTaskId" to "fixture-task", "sessionScope" to scope)).toString(),
        evaluatorVersion = "reviewed-first-choice-v1", confidence = 0.55f, isValid = true, validityReason = null,
        promptId = "fixture-final", recordingUri = null, createdAt = 42L, skillId = C1SkillDomain.PRAGMATICS.id
    )

    private fun resolve(
        progress: SessionResumePlanner.StoredProgress? = stored,
        liveQueue: List<DailySessionBeat> = live,
        observations: List<LearningObservationEntity> = listOf(receipt),
        day: String = "2026-12-17", epoch: Long = 20_804L, offset: Int = 2,
        length: SessionLength = SessionLength.STANDARD
    ) = SessionResumePlanner.reviewedRepairReceipt(progress, liveQueue, observations, day, epoch, offset, length)

    @Test fun `cold receipt is read-only and leaves the live queue and stored navigation untouched`() {
        val before = SessionResumePlanner.plan(stored, live, 20_804L)
        assertEquals(ReviewedDailyRepair.Recovery(last, beatId, 42L), resolve())
        assertEquals(before, SessionResumePlanner.plan(stored, live, 20_804L))
        assertEquals(setOf("earlier"), stored.completedBeatIds)
        assertEquals(listOf("next"), live.map { it.id })
    }

    @Test fun `missing scope changed route and resolved steps cannot summon an assessment`() {
        assertNull(resolve(observations = listOf(receipt.copy(rawEvidenceJson = "{}"))))
        assertNull(resolve(observations = listOf(receipt.copy(evaluatorVersion = "fixture-invalid"))))
        assertNull(resolve(observations = listOf(receipt.copy(scorePercent = null))))
        assertNull(resolve(observations = listOf(receipt.copy(itemVersion = "MEETING_REGISTER:"))))
        assertNull(resolve(observations = emptyList()))
        assertNull(resolve(progress = null))
        assertNull(resolve(offset = 3))
        assertNull(resolve(length = SessionLength.QUICK))
        assertNull(resolve(day = "2026-12-18", epoch = 20_805L))
        assertNull(resolve(liveQueue = live + live.single().copy(id = beatId)))
        assertNull(resolve(progress = stored.copy(completedBeatIds = setOf(beatId))))
        assertNull(resolve(progress = stored.copy(skippedBeatIds = setOf(beatId))))
        assertNull(resolve(progress = stored.copy(queueSignature = "next|$last")))
    }
}
