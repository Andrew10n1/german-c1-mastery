package com.example

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.PlacementBankLoader
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.settings.ContentPrefs
import com.example.data.settings.OnboardingPrefs
import com.example.data.settings.SessionProgressPrefs
import com.example.data.settings.contentDataStore
import com.example.data.settings.onboardingDataStore
import com.example.data.settings.sessionProgressDataStore
import com.example.domain.engine.ADAPTIVE_STAGE_REMEDIATE
import com.example.domain.engine.ADAPTIVE_STAGE_TRANSFER
import com.example.domain.engine.ADAPTIVE_TASK_PENDING
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.engine.CheckIn
import com.example.domain.engine.CheckInSkillStore
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementDraftStore
import com.example.domain.engine.PlacementResponseLog
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.ReviewedDailyRepair
import com.example.domain.engine.SessionLength
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.engine.reviewedRepairChoice
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.RepairProbeOperation
import com.example.domain.model.RepairProbeReview
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Deliberately invoked by the offline QA harness. This class is in the instrumentation APK only. */
@RunWith(AndroidJUnit4::class)
class AuditColdReopenDeviceFixture {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext.applicationContext
    private val dao get() = AppDatabase.getInstance(context).diagnosticDao()
    private val progressDir get() = ListeningTime.progressDir(context.filesDir)
    private val taskId = "qa-reviewed-repair-task-v1"
    private val receiptRevision = "qa-reviewed-repair-v1"
    private val operation = RepairProbeOperation.MEETING_REGISTER

    private fun authorizedFixture() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("sonareFixture") == "1")
        check(BuildConfig.DEBUG && context.packageName == "com.aistudio.germanc1.vxmqpl.debug")
        check(Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish") { "Disposable emulator required" }
    }

    private suspend fun readyController(): DiagnosticController {
        val controller = DiagnosticController(dao, C1CurriculumRepository.getInstance(context), geminiService = GeminiC1Service())
        controller.ensureInitialized()
        val cfg = requireNotNull(dao.getControllerConfigOnce())
        dao.upsertControllerConfig(cfg.copy(diagnosticCalibrated = true))
        context.onboardingDataStore.edit { it[OnboardingPrefs.ONBOARDING_COMPLETED] = true }
        return controller
    }

    @Test fun seedReviewedBeforeTransition() = runBlocking { seedReviewed(advanced = false) }

    @Test fun seedReviewedAfterTransition() = runBlocking { seedReviewed(advanced = true) }

    private suspend fun seedReviewed(advanced: Boolean) {
        authorizedFixture()
        val controller = readyController()
        assertNull("Reset the disposable app data between fixture modes", dao.getAdaptiveLearningTask(taskId))
        val now = System.currentTimeMillis()
        val epoch = ProgressSeries.epochDay(now, TimeZone.getDefault())
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(now))
        val task = AdaptiveLearningTaskEntity(
            taskId = taskId, planId = "qa-reviewed-plan", skillId = C1SkillDomain.PRAGMATICS.id,
            targetPillarId = C1Pillar.RHETORIK.id, evidenceCount = 3, evidenceSummaryDe = "Synthetische QA-Daten",
            objectiveDe = "QA-Prüfroute", scaffoldingLevel = 0, taskConstraintDe = "QA",
            successCriteriaDe = "QA", minimumScorePercent = 70, maxAttempts = 2, retryRuleDe = "QA",
            delayedTransferTaskDe = "QA", transferDelayHours = 24,
            interventionType = AdaptiveInterventionType.CONTRASTIVE_REPAIR.name, stage = ADAPTIVE_STAGE_REMEDIATE,
            cycleNumber = 1, attemptedCount = 0, correctCount = 0, dueAt = now - 60_000L,
            status = ADAPTIVE_TASK_PENDING, sourceResourceTitle = null, sourceResourceUrl = null,
            sourceResourceSummary = null, createdAt = now - 60_000L, updatedAt = now - 60_000L
        )
        dao.upsertAdaptiveLearningTask(task)
        val base = C1CurriculumRepository.getInstance(context).getAllQuizItems().first()
        val items = (1..3).map { number -> base.copy(
            id = "qa-reviewed-repair-item-$number", pillar = C1Pillar.RHETORIK,
            contextSnippet = "Synthetischer Kontext $number", promptDe = "Synthetische Aufgabe $number",
            options = listOf("Erste Möglichkeit", "Zweite Möglichkeit"), correctIndex = 0,
            explanationDe = "Synthetische Erklärung", assessedSkillId = C1SkillDomain.PRAGMATICS.id,
            originalWordingOnly = false, spokenAudioText = null,
            remediationTaskId = taskId, remediationStage = task.stage, remediationCycle = task.cycleNumber,
            repairReview = RepairProbeReview(receiptRevision, operation)
        ) }
        assertEquals(items, ReviewedDailyRepair.select(task, items))
        val beatId = ReviewedDailyRepair.BEAT_PREFIX + ReviewedDailyRepair.observationId(items.first())
        // Use real app keys, but do not add synthetic quiz items to the content bank or live optimizer.
        context.contentDataStore.edit { it[ContentPrefs.STINT_OFFSET_V1] = "$day:0" }
        context.sessionProgressDataStore.edit {
            val suffix = SessionResumePlanner.storageSuffix(SessionLength.STANDARD)
            it[SessionProgressPrefs.epochDay(suffix)] = epoch
            it[SessionProgressPrefs.queueSignature(suffix)] = beatId
            it[SessionProgressPrefs.completedBeatIds(suffix)] = emptySet()
            it[SessionProgressPrefs.skippedBeatIds(suffix)] = emptySet()
            it[SessionProgressPrefs.startedAt(suffix)] = now - 2_000L
        }
        val scope = JSONObject(mapOf("dayKey" to day, "stintOffset" to 0,
            "sessionLengthId" to SessionLength.STANDARD.id, "beatId" to beatId))
        items.forEachIndexed { index, item ->
            val at = now - 20L + index
            val raw = JSONObject(mapOf("itemId" to item.id, "selectedIndex" to 0,
                "lastInBurst" to (index == 2), "remediationTaskId" to taskId, "sessionScope" to scope))
            dao.commitReviewedRepairFirstChoice(
                LearningObservationEntity(
                    observationId = ReviewedDailyRepair.observationId(item), sessionId = null,
                    taskType = ReviewedDailyRepair.OBSERVATION_TYPE, itemVersion = "${operation.name}:$receiptRevision",
                    pillarId = null, scorePercent = 100, dimensionsJson = "{}", rawEvidenceJson = raw.toString(),
                    evaluatorVersion = "reviewed-first-choice-v1", confidence = 0.55f, isValid = true,
                    validityReason = null, promptId = item.id, recordingUri = null, createdAt = at,
                    skillId = C1SkillDomain.PRAGMATICS.id
                ),
                AdaptiveTaskEvidenceEntity(taskId, task.stage, task.cycleNumber, item.id, true, 100, at)
            )
        }
        val finalId = ReviewedDailyRepair.observationId(items.last())
        assertNotNull(dao.getLearningObservationById(finalId))
        if (advanced) assertEquals(0, controller.reviewedRepairChoice(items.last()))
        assertEquals(if (advanced) ADAPTIVE_STAGE_TRANSFER else ADAPTIVE_STAGE_REMEDIATE,
            dao.getAdaptiveLearningTask(taskId)?.stage)
        emit("sonare_fixture", JSONObject(mapOf("mode" to if (advanced) "after" else "before",
            "firstBeatId" to beatId, "finalReceiptId" to finalId)).toString())
    }

    @Test fun seedLegacyMixedCheckIn() = runBlocking {
        authorizedFixture()
        readyController()
        val all = PlacementBankLoader.load(context)
        val bank = PlacementCat.assessedBank(all)
        val retained = bank.single { it.id == "plc-adjn-1" }
        val retired = all.single { it.id == "wp-244919819-1216" }
        check(retired.excludeFromAssessment)
        val cfg = CheckIn.config(emptySet()).copy(seTarget = 0.0)
        var eligible = PlacementCat.State(0x514132L).with(PlacementCat.Response(retained.id, retained.correctIndex))
        while (eligible.responses.size < cfg.maxItems - 1) {
            val item = requireNotNull(PlacementCat.nextItem(bank, eligible, cfg))
            eligible = eligible.with(PlacementCat.Response(item.id, item.correctIndex))
        }
        val old = eligible.copy(responses = eligible.responses.take(1) +
            PlacementCat.Response(retired.id, retired.correctIndex) + eligible.responses.drop(1))
        assertEquals(cfg.maxItems, old.responses.size)
        val receiptId = "placement:check-in:${digest(old.encode())}"
        assertNull("Reset the disposable app data between fixture modes", dao.getControllerDecisionById(receiptId))
        val oldAt = System.currentTimeMillis() - 35 * ProgressSeries.DAY_MS
        val prior = dao.getAllPillarMasteryOnce().single { it.pillarId == retained.pillar.id }
        val receipt = ControllerDecisionRecordEntity(receiptId, "PLACEMENT_COMPLETION", "check-in",
            "Synthetisches abgeschlossenes Check-in", "[]", "placement-completion-v1", oldAt)
        dao.commitPlacementCompletion(receipt, listOf(prior.copy(masteryScore = 63f)), false)
        LevelHistoryStore(progressDir).append(oldAt, 0.1, 0.4, "B2.2", true, receiptId,
            "controlled-tasks-v2:GRAMMATIK=${old.responses.size}")
        val store = PlacementDraftStore(progressDir)
        val draft = PlacementDraftStore.Draft(old.encode(), skipSpeaking = true)
        store.save(PlacementDraftStore.Kind.CHECK_IN, draft)
        assertEquals(draft, store.load(PlacementDraftStore.Kind.CHECK_IN))
        emit("sonare_fixture", JSONObject(mapOf("mode" to "legacy", "receiptId" to receiptId,
            "retiredItemId" to retired.id, "retainedItemId" to retained.id)).toString())
    }

    /** Read-only evidence digest: the normal app may clear the acknowledged legacy draft; compare it separately. */
    @Test fun snapshotWriteFree() = runBlocking {
        authorizedFixture()
        val task = dao.getAdaptiveLearningTask(taskId)
        val evidence = dao.getAdaptiveTaskEvidence(taskId, ADAPTIVE_STAGE_REMEDIATE, 1).sortedBy { it.itemId }
        val observations = dao.getRecentLearningObservations(200).sortedBy { it.observationId }
        val decisions = dao.getControllerDecisionRecords().filter {
            it.decisionType == "PLACEMENT_COMPLETION" || it.decisionType == "ADAPTIVE_OUTCOME"
        }.sortedBy { it.decisionId }
        val rows = dao.getAllPillarMasteryOnce().sortedBy { it.pillarId }
        emit("sonare_snapshot", JSONObject(mapOf(
            "taskStage" to (task?.stage ?: "none"), "taskDigest" to digest(task.toString()),
            "adaptiveEvidenceCount" to evidence.size, "adaptiveEvidenceDigest" to digest(evidence.toString()),
            "observationsCount" to observations.size, "observationsDigest" to digest(observations.toString()),
            "decisionsCount" to decisions.size, "decisionsDigest" to digest(decisions.toString()),
            "masteryDigest" to digest(rows.toString()),
            "calibrated" to (dao.getControllerConfigOnce()?.diagnosticCalibrated ?: false),
            "levelsDigest" to digestFile("level_history.tsv"), "levelsCount" to LevelHistoryStore(progressDir).load().size,
            "skillsDigest" to digestFile(CheckInSkillStore.FILE_NAME),
            "responseLogDigest" to digestFile(PlacementResponseLog.FILE_NAME),
            "draftDigest" to digestFile(PlacementDraftStore.FILE_NAME),
            "draftPresent" to (PlacementDraftStore(progressDir).load(PlacementDraftStore.Kind.CHECK_IN) != null)
        )).toString())
    }

    private fun digestFile(filename: String): String = File(progressDir, filename).let { f ->
        if (f.isFile) digest(f.readText()) else "absent"
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun emit(key: String, text: String) = instrumentation.sendStatus(2, Bundle().apply { putString(key, text) })

}
