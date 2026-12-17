package com.example

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ai.GeminiC1Service
import com.example.data.backup.AutoBackup
import com.example.data.backup.BackupOutcome
import com.example.data.backup.BackupPreviewBuilder
import com.example.data.backup.LearnerDataBackup
import com.example.data.backup.LocalProfileStore
import com.example.data.backup.SonareBackupFormat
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
import com.example.domain.engine.PlacementDictation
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

    private data class HistoricalCheckIn(
        val version: String, val encoded: String, val hash: String, val coverage: String,
        val theta: Double, val se: Double, val band: String
    )

    // Frozen from check-in CAT execution on 99ecd419, using that revision's parser and eligibility.
    // Synthetic answers only: 16-item Check-in budget, no speech or private data.
    @Test fun seedHistoricalCheckInV1() = runBlocking {
        seedHistoricalCheckIn(HistoricalCheckIn(
            "v1",
            "v1;1;gr_fokuspartikeln_02:0,pack_modalpartikeln_q01:0,lesen_t2_satz_wp9508_q2:1,plc-va-d02:1,plc-adjn-1:3,dikt_tat_10:1,plc-konj-1:1,tat-2496787:3,lesen_t4_zuord_wp115_q3:1,wp-269419938-837:0,wp-262898164-1703:3,dikt_tat_05:0,gr_fokuspartikeln_08:2,plc-modal-1:0,plc-va-d04:0,wp-263019770-277:3",
            "0f7ddbbc268a09c98df3928f91290aaf9525174f76f78f8ce248b7fbd64c06de",
            "controlled-tasks-v2:GRAMMATIK=12,HOEREN=2,LESEN=2,adjektiv_nomen=2,konjunktiv=1,modalpartikeln=2,nomen_verb=1,nominalisierung=1,rhetorik=2,satzgefuege=1,verb_adverb=2",
            0.20796627, 0.51748633, "C1.1"
        ))
    }

    // Frozen from check-in CAT execution on bf6db837, using that revision's parser and eligibility.
    // Synthetic answers only: 16-item Check-in budget, no speech or private data.
    private fun historicalV2() = HistoricalCheckIn(
            "v2",
            "v1;1;gr_adjektivdeklination_02:2,gr_adjektiv-praepositionen_11:1,lesen_t2_satz_wp9508_q2:1,gr_fokuspartikeln_08:3,gr_wortbildung-adjektiv_03:1,dikt_tat_10:1,pack_modalpartikeln_q01:0,plc-konj-1:2,lesen_t4_zuord_wp115_q3:1,plc-va-d02:0,plc-adjn-1:3,dikt_tat_05:0,gr_wortbildung-nomen_04:3,gr_akkusativ-zeitangaben_06:1,gr_gliederungsadverbien_01:2,gr_adjektiv-praepositionen_09:0",
            "1abefc3613acd0db387ebe2f4ae3e87aa2c16c13903077c10e1ebde8e6a15de0",
            "controlled-tasks-v3:GRAMMATIK=12,HOEREN=2,LESEN=2,adjektiv_nomen=1,konjunktiv=1,modalpartikeln=1,nomen_verb=2,nominalisierung=2,rhetorik=2,satzgefuege=2,verb_adverb=1",
            0.19225661, 0.47800452, "B2.2"
        )

    @Test fun seedHistoricalCheckInV2() = runBlocking { seedHistoricalCheckIn(historicalV2()) }

    private suspend fun seedHistoricalCheckIn(fixture: HistoricalCheckIn) {
        authorizedFixture()
        readyController()
        val bank = PlacementBankLoader.load(context)
        val byId = bank.associateBy { it.id }
        val prior = requireNotNull(PlacementCat.State.decode(fixture.encoded))
        check(prior.responses.size == CheckIn.config(emptySet()).maxItems)
        check(prior.responses.all { byId[it.itemId]?.options?.indices?.contains(it.chosenIndex) == true })
        val reviewedOnly = PlacementCat.assessedState(bank, prior)
        check(reviewedOnly.responses.size < prior.responses.size)
        check(prior.responses.count { byId[it.itemId]?.isDictation == true } == 2)
        check(reviewedOnly.responses.none { byId[it.itemId]?.isDictation == true })
        val lookup = if (fixture.version == "v1") PlacementCat.preClampReceiptState(bank, prior)
            else PlacementCat.preDictationHoldReceiptState(bank, prior)
        check(lookup.encode() == fixture.encoded && digest(lookup.encode()) == fixture.hash)
        val receiptId = "placement:check-in:${fixture.hash}"
        check(dao.getControllerDecisionById(receiptId) == null)
        val oldAt = System.currentTimeMillis() - 35 * ProgressSeries.DAY_MS
        val receipt = ControllerDecisionRecordEntity(receiptId, "PLACEMENT_COMPLETION", "check-in",
            "Synthetisches abgeschlossenes Check-in", "[]", "placement-completion-${fixture.version}", oldAt)
        val mastery = dao.getAllPillarMasteryOnce().single { it.pillarId == C1Pillar.ADJEKTIV_NOMEN.id }
        dao.commitPlacementCompletion(receipt, listOf(mastery.copy(masteryScore = 63f)), false)
        LevelHistoryStore(progressDir).append(oldAt, fixture.theta, fixture.se, fixture.band, true, receiptId, fixture.coverage)
        val store = PlacementDraftStore(progressDir)
        val draft = PlacementDraftStore.Draft(prior.encode(), skipSpeaking = true)
        store.save(PlacementDraftStore.Kind.CHECK_IN, draft)
        assertEquals(draft, store.load(PlacementDraftStore.Kind.CHECK_IN))
        emit("sonare_fixture", JSONObject(mapOf("mode" to "legacy-${fixture.version}", "receiptId" to receiptId,
            "responses" to prior.responses.size, "dictationResponses" to 2)).toString())
    }

    @Test fun seedHistoricalWrongKind() = runBlocking { seedMismatchedReceipt(wrongKind = true) }

    @Test fun seedHistoricalWrongDigest() = runBlocking { seedMismatchedReceipt(wrongKind = false) }

    /** Use a real historical answer prefix so the unmatched draft is still unfinished after filtering. */
    private suspend fun seedMismatchedReceipt(wrongKind: Boolean) {
        authorizedFixture()
        readyController()
        val fixture = historicalV2()
        val bank = PlacementBankLoader.load(context)
        val prior = requireNotNull(PlacementCat.State.decode(fixture.encoded)).truncated(6)
        val current = PlacementCat.assessedState(bank, prior)
        check(prior.responses.size == 6 && current.responses.size == 5)
        check(PlacementCat.nextItem(PlacementCat.assessedBank(bank), current, CheckIn.config(emptySet())) != null)
        val kind = if (wrongKind) "initial" else "check-in"
        val last = prior.responses.last()
        val changed = if (wrongKind) prior else prior.truncated(5).with(last.copy(chosenIndex = 1 - last.chosenIndex))
        check(wrongKind || digest(prior.encode()) != digest(changed.encode()))
        val receiptId = "placement:$kind:${digest(changed.encode())}"
        check(dao.getControllerDecisionById(receiptId) == null)
        val oldAt = System.currentTimeMillis() - 35 * ProgressSeries.DAY_MS
        val receipt = ControllerDecisionRecordEntity(receiptId, "PLACEMENT_COMPLETION",
            if (wrongKind) "placement" else "check-in", "Synthetische Kontroll-Sicherung", "[]",
            "placement-completion-v2", oldAt)
        dao.commitPlacementCompletion(receipt, emptyList(), false)
        LevelHistoryStore(progressDir).append(oldAt, fixture.theta, fixture.se, fixture.band, true, receiptId, fixture.coverage)
        val store = PlacementDraftStore(progressDir)
        val draft = PlacementDraftStore.Draft(prior.encode(), skipSpeaking = true)
        store.save(PlacementDraftStore.Kind.CHECK_IN, draft)
        assertEquals(draft, store.load(PlacementDraftStore.Kind.CHECK_IN))
        emit("sonare_fixture", JSONObject(mapOf("mode" to if (wrongKind) "legacy-wrong-kind" else "legacy-wrong-digest",
            "receiptId" to receiptId, "responses" to 6, "remainingScoredResponses" to 5)).toString())
    }

    /** Test the first-run dialog only. This is a local fixture, never Android OS transport evidence. */
    @Test fun seedSyntheticAutoRestoreOffer() = runBlocking {
        authorizedFixture()
        check(!AutoBackup.isSetupDone(context) && !AutoBackup.file(context).exists())
        check(!LocalProfileStore.load(context).exists)
        val name = "QA Beispiel"
        val initials = "QB"
        val now = System.currentTimeMillis()
        LocalProfileStore.save(context, name, initials, now)
        val bridge = LearnerDataBackup(context, AppDatabase.getInstance(context))
        val bytes = bridge.export(passphrase = null, deviceLabel = "Synthetic QA", appVersion = "qa", nowMs = now)
        val opened = SonareBackupFormat.open(bytes, null, bridge.currentRoomVersion()) as? BackupOutcome.Ok
            ?: error("The real exporter did not produce a readable snapshot")
        check(!opened.value.header.encrypted)
        val profile = BackupPreviewBuilder.profileOf(opened.value.payload)
        check(profile.displayName == name && profile.avatarInitials == initials)
        LocalProfileStore.delete(context)
        check(!LocalProfileStore.load(context).exists)
        val file = AutoBackup.file(context)
        check(file.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
        file.writeBytes(bytes)
        check(AutoBackup.hasRestorableSnapshot(context))
        emit("sonare_fixture", JSONObject(mapOf("mode" to "synthetic-auto-restore", "setupDone" to false,
            "snapshotVerified" to true, "osTransport" to false)).toString())
    }

    @Test fun verifyDictationScorerOnDevice() {
        authorizedFixture()
        val item = PlacementBankLoader.load(context).single { it.id == "dikt_tat_06" }
        check(item.isDictation && item.excludeFromAssessment)
        val reference = requireNotNull(item.referenceTextDe)
        val conventionalKeyboard = reference.replace("Gerücht", "Geruecht")
        val negated = reference.replace("hat.", "nicht hat.")
        check(conventionalKeyboard != reference && negated != reference)
        check(PlacementDictation.chosenIndex(reference, conventionalKeyboard) == PlacementDictation.RIGHT)
        check(PlacementDictation.wordShare(reference, conventionalKeyboard) == 1.0)
        check(PlacementDictation.chosenIndex(reference, negated) == PlacementDictation.WRONG)
        check(PlacementDictation.wordShare(reference, negated) < 1.0)
        emit("sonare_fixture", JSONObject(mapOf("mode" to "dictation-scoring", "keyboardVariant" to "RIGHT",
            "insertedNegation" to "WRONG", "availableForAssessment" to false)).toString())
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
        val levelHistory = LevelHistoryStore(progressDir).load()
        emit("sonare_snapshot", JSONObject(mapOf(
            "taskStage" to (task?.stage ?: "none"), "taskDigest" to digest(task.toString()),
            "adaptiveEvidenceCount" to evidence.size, "adaptiveEvidenceDigest" to digest(evidence.toString()),
            "observationsCount" to observations.size, "observationsDigest" to digest(observations.toString()),
            "decisionsCount" to decisions.size, "decisionsDigest" to digest(decisions.toString()),
            "masteryDigest" to digest(rows.toString()),
            "calibrated" to (dao.getControllerConfigOnce()?.diagnosticCalibrated ?: false),
            "levelsDigest" to digestFile("level_history.tsv"), "levelsCount" to levelHistory.size,
            "checkInDue" to (CheckIn.status(levelHistory, System.currentTimeMillis()) is CheckIn.Status.Due),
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
