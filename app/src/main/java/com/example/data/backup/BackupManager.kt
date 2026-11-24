package com.example.data.backup

import com.example.data.local.AppDatabase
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
 * activity) from Room into [BackupMerge.Snapshot], writes it to a file, and
 * applies a backup file back into Room using the newer-stamp-wins merge.
 *
 * Diagnostic/AI-cache tables are deliberately excluded: they are reproducible
 * and would only bloat the file.
 */
object BackupManager {

    private const val T_WORDS = "saved_word_senses"
    private const val T_SRS = "srs_card_state"
    private const val T_PILLAR = "pillar_mastery"
    private const val T_ERROR = "error_patterns"
    private const val T_DAILY = "daily_activity"

    suspend fun snapshot(db: AppDatabase, deviceLabel: String): BackupMerge.Snapshot {
        val dao = db.diagnosticDao()
        val vocab = db.savedVocabularyDao().getAllOnce()
        return BackupMerge.Snapshot(
            schemaVersion = BackupMerge.SCHEMA_VERSION,
            deviceLabel = deviceLabel,
            createdAt = System.currentTimeMillis(),
            tables = mapOf(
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
        )
    }

    suspend fun exportTo(db: AppDatabase, deviceLabel: String, file: File): Result<File> = runCatching {
        val text = BackupMerge.envelope(snapshot(db, deviceLabel)).toString(2)
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { tmp.delete(); error("Backup-Datei konnte nicht geschrieben werden") }
        file
    }

    /** Parses, merges over local rows and upserts the winners into Room. */
    suspend fun restoreFrom(db: AppDatabase, file: File): Result<Int> = runCatching {
        val incoming = BackupMerge.parse(file.readText())
            ?: error("Kein gültiges Backup (falsches Format)")
        val dao = db.diagnosticDao()
        val vocabDao = db.savedVocabularyDao()
        var applied = 0

        val localWords = vocabDao.getAllOnce().associate {
            it.id to BackupMerge.rowOf(it.id, it.createdAt, JSONObject())
        }
        val incomingWords = incoming.tables[T_WORDS].orEmpty()
        for (row in incomingWords) {
            val d = row.payload
            val local = localWords[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            vocabDao.insert(
                SavedWordSenseEntity(
                    id = row.id, senseKey = d.getString("senseKey"), word = d.getString("word"),
                    lemma = d.getString("lemma"), meaningDe = d.getString("meaningDe"),
                    translation = d.getString("translation"), targetLanguage = d.getString("targetLanguage"),
                    registerDe = d.getString("registerDe"), exampleDe = d.getString("exampleDe"),
                    contextSentence = d.getString("contextSentence"), sourceTitle = d.getString("sourceTitle"),
                    sourceUrl = d.optString("sourceUrl").ifEmpty { null }, provenance = d.getString("provenance"),
                    createdAt = row.stamp
                )
            )
            applied++
        }

        val localSrs = dao.getAllSrsStatesOnce().associate {
            it.cardId to BackupMerge.rowOf(it.cardId, it.lastReviewedAt, JSONObject())
        }
        for (row in incoming.tables[T_SRS].orEmpty()) {
            val local = localSrs[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            dao.upsertSrsState(
                SrsCardStateEntity(
                    cardId = row.id, stabilityDays = d.getDouble("stabilityDays").toFloat(),
                    difficulty = d.getDouble("difficulty").toFloat(), repetitions = d.getInt("repetitions"),
                    lapses = d.getInt("lapses"), nextReviewAt = d.getLong("nextReviewAt"),
                    lastQuality = d.getInt("lastQuality"), lastReviewedAt = row.stamp
                )
            )
            applied++
        }

        val localPillar = dao.getAllPillarMasteryOnce().associate {
            it.pillarId to BackupMerge.rowOf(it.pillarId, it.lastPracticedAt, JSONObject())
        }
        for (row in incoming.tables[T_PILLAR].orEmpty()) {
            val local = localPillar[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            dao.upsertAllPillarMastery(
                listOf(
                    PillarMasteryEntity(
                        pillarId = row.id, masteryScore = d.getDouble("masteryScore").toFloat(),
                        confidenceSigma = d.getDouble("confidenceSigma").toFloat(),
                        targetDifficultyTier = d.getInt("targetDifficultyTier"),
                        attemptsCount = d.getInt("attemptsCount"), correctCount = d.getInt("correctCount"),
                        recentStreak = d.getInt("recentStreak"),
                        visualSlidesCompleted = d.getInt("visualSlidesCompleted"),
                        activityCompletionCount = d.getInt("activityCompletionCount"),
                        lastPracticedAt = row.stamp
                    )
                )
            )
            applied++
        }

        val localError = dao.getErrorPatternsOnce().associate {
            it.archetypeId to BackupMerge.rowOf(it.archetypeId, it.lastTriggeredAt, JSONObject())
        }
        for (row in incoming.tables[T_ERROR].orEmpty()) {
            val local = localError[row.id]
            if (local != null && local.stamp >= row.stamp) continue
            val d = row.payload
            dao.upsertAllErrorPatterns(
                listOf(
                    ErrorPatternEntity(
                        archetypeId = row.id, errorCount = d.getInt("errorCount"),
                        remediationCount = d.getInt("remediationCount"), lastTriggeredAt = row.stamp
                    )
                )
            )
            applied++
        }

        for (row in incoming.tables[T_DAILY].orEmpty()) {
            val d = row.payload
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    epochDay = row.id.toLong(), activityCount = d.getInt("activityCount"),
                    lastActivityAt = row.stamp
                )
            )
            applied++
        }
        applied
    }
}
