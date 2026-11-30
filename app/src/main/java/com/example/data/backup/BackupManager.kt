package com.example.data.backup

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import org.json.JSONObject
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Android bridge for the backup envelope: collects the irreplaceable learning
 * state (saved words, SRS schedule, pillar mastery, error ledger, daily
 * activity, controller config — streak, XP, daily goal) from Room into
 * [BackupMerge.Snapshot], writes it to a file, and applies a backup file back
 * into Room using the newer-stamp-wins merge.
 *
 * Diagnostic/AI-cache tables are deliberately excluded: they are reproducible
 * and would only bloat the file.
 *
 * The backup file is plain, unencrypted JSON (D25). It is only written on an
 * explicit user export, and it should only ever be stored where the user
 * puts it — there is no automatic upload or cloud sync.
 */
object BackupManager {

    private const val T_WORDS = "saved_word_senses"
    private const val T_SRS = "srs_card_state"
    private const val T_PILLAR = "pillar_mastery"
    private const val T_ERROR = "error_patterns"
    private const val T_DAILY = "daily_activity"
    private const val T_CONFIG = "controller_config"

    suspend fun snapshot(db: AppDatabase, deviceLabel: String): BackupMerge.Snapshot {
        val dao = db.diagnosticDao()
        val vocab = db.savedVocabularyDao().getAllOnce()
        val tables = mutableMapOf(
            T_WORDS to vocab.map {
                BackupMerge.rowOf(
                    it.id, it.createdAt, JSONObject()
                        .put("senseKey", it.senseKey).put("word", it.word).put("lemma", it.lemma)
                        .put("meaningDe", it.meaningDe).put("translation", it.translation)
                        .put("targetLanguage", it.targetLanguage).put("registerDe", it.registerDe)
                        .put("exampleDe", it.exampleDe).put("contextSentence", it.contextSentence)
                        .put("sourceTitle", it.sourceTitle).put("sourceUrl", it.sourceUrl ?: "")
                        .put("provenance", it.provenance)
                )
            },
            T_SRS to dao.getAllSrsStatesOnce().map {
                BackupMerge.rowOf(
                    it.cardId, it.lastReviewedAt, JSONObject()
                        .put("stabilityDays", it.stabilityDays.toDouble()).put("difficulty", it.difficulty.toDouble())
                        .put("repetitions", it.repetitions).put("lapses", it.lapses)
                        .put("nextReviewAt", it.nextReviewAt).put("lastQuality", it.lastQuality)
                )
            },
            T_PILLAR to dao.getAllPillarMasteryOnce().map {
                BackupMerge.rowOf(
                    it.pillarId, it.lastPracticedAt, JSONObject()
                        .put("masteryScore", it.masteryScore.toDouble()).put("confidenceSigma", it.confidenceSigma.toDouble())
                        .put("targetDifficultyTier", it.targetDifficultyTier).put("attemptsCount", it.attemptsCount)
                        .put("correctCount", it.correctCount).put("recentStreak", it.recentStreak)
                        .put("visualSlidesCompleted", it.visualSlidesCompleted)
                        .put("activityCompletionCount", it.activityCompletionCount)
                )
            },
            T_ERROR to dao.getErrorPatternsOnce().map {
                BackupMerge.rowOf(
                    it.archetypeId, it.lastTriggeredAt, JSONObject()
                        .put("errorCount", it.errorCount).put("remediationCount", it.remediationCount)
                )
            },
            T_DAILY to dao.observeDailyActivity().first().map {
                BackupMerge.rowOf(
                    it.epochDay.toString(), it.lastActivityAt, JSONObject()
                        .put("activityCount", it.activityCount)
                )
            }
        )
        // D25 (29 Nov 2026): controller_config carries the streak, total XP
        // and daily goal — a restore used to silently drop them. The row is
        // a singleton, so its stamp is the day number
        // (lastActiveEpochDay): day-granularity newer-wins on restore.
        val config = dao.getControllerConfigOnce()
        if (config != null) {
            tables[T_CONFIG] = listOf(
                BackupMerge.rowOf(
                    config.id.toString(), config.lastActiveEpochDay, JSONObject()
                        .put("strategyModeId", config.strategyModeId)
                        .put("dailyGoalMinutes", config.dailyGoalMinutes)
                        .put("minutesToday", config.minutesToday)
                        .put("streakDays", config.streakDays)
                        .put("totalXp", config.totalXp)
                        .put("lastActiveEpochDay", config.lastActiveEpochDay)
                        .put("diagnosticCalibrated", config.diagnosticCalibrated)
                        .put("selectedContextTrackId", config.selectedContextTrackId)
                        .put("repairRequestSessions", config.repairRequestSessions)
                        .put("recoverySessions", config.recoverySessions)
                        .put("repairStuckSessions", config.repairStuckSessions)
                )
            )
        }
        return BackupMerge.Snapshot(
            schemaVersion = BackupMerge.SCHEMA_VERSION,
            deviceLabel = deviceLabel,
            createdAt = System.currentTimeMillis(),
            tables = tables
        )
    }

    suspend fun exportTo(db: AppDatabase, deviceLabel: String, file: File): Result<File> = runCatching {
        val text = BackupMerge.envelope(snapshot(db, deviceLabel)).toString(2)
        // D25 (29 Nov 2026): File(file.parentFile, …) NPEs when the target
        // has no parent directory (a bare filename).
        val parent = file.parentFile ?: error("Backup-Datei hat kein Verzeichnis")
        val tmp = File(parent, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { tmp.delete(); error("Backup-Datei konnte nicht geschrieben werden") }
        file
    }

    /**
     * Parses, merges over local rows and upserts the winners into Room.
     *
     * C-D4 (29 Nov 2026): restore is validate-then-write. Phase 1 constructs
     * every entity first — every throwing payload read (`getString` /
     * `getInt` / `toLong`) happens before a single row is written, so a
     * malformed backup can never half-apply. Phase 2 then applies the
     * winners. The daily-activity loop now gets the same newer-wins guard
     * as the other tables (it used to overwrite unconditionally, losing the
     * newer local day).
     */
    suspend fun restoreFrom(db: AppDatabase, file: File): Result<Int> = runCatching {
        val incoming = BackupMerge.parse(file.readText())
            ?: error("Kein gültiges Backup (falsches Format)")
        val dao = db.diagnosticDao()
        val vocabDao = db.savedVocabularyDao()

        // ── Phase 1: validate + construct ──────────────────────────────────
        val wordsToInsert = mutableListOf<SavedWordSenseEntity>()
        val localWords = vocabDao.getAllOnce().associate {
            it.id to BackupMerge.rowOf(it.id, it.createdAt, JSONObject())
        }
        for (row in incoming.tables[T_WORDS].orEmpty()) {
            val d = row.payload
            val local = localWords[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            wordsToInsert += SavedWordSenseEntity(
                id = row.id, senseKey = d.getString("senseKey"), word = d.getString("word"),
                lemma = d.getString("lemma"), meaningDe = d.getString("meaningDe"),
                translation = d.getString("translation"), targetLanguage = d.getString("targetLanguage"),
                registerDe = d.getString("registerDe"), exampleDe = d.getString("exampleDe"),
                contextSentence = d.getString("contextSentence"), sourceTitle = d.getString("sourceTitle"),
                sourceUrl = d.optString("sourceUrl").ifEmpty { null }, provenance = d.getString("provenance"),
                createdAt = row.stamp
            )
        }

        val srsToUpsert = mutableListOf<SrsCardStateEntity>()
        val localSrs = dao.getAllSrsStatesOnce().associate {
            it.cardId to BackupMerge.rowOf(it.cardId, it.lastReviewedAt, JSONObject())
        }
        for (row in incoming.tables[T_SRS].orEmpty()) {
            val local = localSrs[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            srsToUpsert += SrsCardStateEntity(
                cardId = row.id, stabilityDays = d.getDouble("stabilityDays").toFloat(),
                difficulty = d.getDouble("difficulty").toFloat(), repetitions = d.getInt("repetitions"),
                lapses = d.getInt("lapses"), nextReviewAt = d.getLong("nextReviewAt"),
                lastQuality = d.getInt("lastQuality"), lastReviewedAt = row.stamp
            )
        }

        val pillarsToUpsert = mutableListOf<PillarMasteryEntity>()
        val localPillar = dao.getAllPillarMasteryOnce().associate {
            it.pillarId to BackupMerge.rowOf(it.pillarId, it.lastPracticedAt, JSONObject())
        }
        for (row in incoming.tables[T_PILLAR].orEmpty()) {
            val local = localPillar[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            pillarsToUpsert += PillarMasteryEntity(
                pillarId = row.id, masteryScore = d.getDouble("masteryScore").toFloat(),
                confidenceSigma = d.getDouble("confidenceSigma").toFloat(),
                targetDifficultyTier = d.getInt("targetDifficultyTier"),
                attemptsCount = d.getInt("attemptsCount"), correctCount = d.getInt("correctCount"),
                recentStreak = d.getInt("recentStreak"),
                visualSlidesCompleted = d.getInt("visualSlidesCompleted"),
                activityCompletionCount = d.getInt("activityCompletionCount"),
                lastPracticedAt = row.stamp
            )
        }

        val errorsToUpsert = mutableListOf<ErrorPatternEntity>()
        val localError = dao.getErrorPatternsOnce().associate {
            it.archetypeId to BackupMerge.rowOf(it.archetypeId, it.lastTriggeredAt, JSONObject())
        }
        for (row in incoming.tables[T_ERROR].orEmpty()) {
            val local = localError[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            errorsToUpsert += ErrorPatternEntity(
                archetypeId = row.id, errorCount = d.getInt("errorCount"),
                remediationCount = d.getInt("remediationCount"), lastTriggeredAt = row.stamp
            )
        }

        val dailyToUpsert = mutableListOf<DailyActivityEntity>()
        val localDaily = dao.observeDailyActivity().first().associate {
            it.epochDay to BackupMerge.rowOf(it.epochDay.toString(), it.lastActivityAt, JSONObject())
        }
        for (row in incoming.tables[T_DAILY].orEmpty()) {
            val d = row.payload
            val local = localDaily[row.id.toLong()]
            if (local != null && local.stamp >= row.stamp) continue
            dailyToUpsert += DailyActivityEntity(
                epochDay = row.id.toLong(), activityCount = d.getInt("activityCount"),
                lastActivityAt = row.stamp
            )
        }

        var configToUpsert: ControllerConfigEntity? = null
        val localConfig = dao.getControllerConfigOnce()
        for (row in incoming.tables[T_CONFIG].orEmpty()) {
            val d = row.payload
            if (localConfig != null && localConfig.lastActiveEpochDay >= row.stamp) continue
            configToUpsert = ControllerConfigEntity(
                id = row.id.toInt(), strategyModeId = d.getString("strategyModeId"),
                dailyGoalMinutes = d.getInt("dailyGoalMinutes"),
                minutesToday = d.getInt("minutesToday"), streakDays = d.getInt("streakDays"),
                totalXp = d.getInt("totalXp"), lastActiveEpochDay = d.getLong("lastActiveEpochDay"),
                diagnosticCalibrated = d.getBoolean("diagnosticCalibrated"),
                selectedContextTrackId = d.optString("selectedContextTrackId").ifEmpty { "GENERAL" },
                repairRequestSessions = d.getInt("repairRequestSessions"),
                recoverySessions = d.getInt("recoverySessions"),
                repairStuckSessions = d.getInt("repairStuckSessions")
            )
        }

        // ── Phase 2: apply ──────────────────────────────────────────────────
        // N-C-03: the writes ran as six independent statements, so a failure
        // halfway left a half-restored learner state (words without their SRS
        // cards). One transaction makes the restore all-or-nothing.
        var applied = 0
        db.withTransaction {
            // D25 (29 Nov 2026): `applied` used to count every word row the loop
            // visited, including ones Room IGNOREd as duplicates. Count only
            // rows that actually landed (insert returns -1L on IGNORE).
            for (word in wordsToInsert) if (vocabDao.insert(word) != -1L) applied++
            for (state in srsToUpsert) { dao.upsertSrsState(state); applied++ }
            if (pillarsToUpsert.isNotEmpty()) {
                dao.upsertAllPillarMastery(pillarsToUpsert)
                applied += pillarsToUpsert.size
            }
            if (errorsToUpsert.isNotEmpty()) {
                dao.upsertAllErrorPatterns(errorsToUpsert)
                applied += errorsToUpsert.size
            }
            for (day in dailyToUpsert) { dao.upsertDailyActivity(day); applied++ }
            if (configToUpsert != null) {
                dao.upsertControllerConfig(configToUpsert)
                applied++
            }
        }
        applied
    }
}
