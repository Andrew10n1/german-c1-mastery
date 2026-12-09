package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** A learner-selected sense with its original sentence. Saving is exposure, never a score. */
@Entity(tableName = "saved_word_senses", indices = [Index(value = ["senseKey"], unique = true)])
data class SavedWordSenseEntity(
    @PrimaryKey val id: String,
    val senseKey: String,
    val word: String,
    val lemma: String,
    val meaningDe: String,
    val translation: String,
    val targetLanguage: String,
    val registerDe: String,
    val exampleDe: String,
    val contextSentence: String,
    val sourceTitle: String,
    val sourceUrl: String?,
    val provenance: String,
    val createdAt: Long
)

data class SavedWordReviewItem(
    @Embedded val word: SavedWordSenseEntity,
    val nextReviewAt: Long?
)

/** Saved word plus the FSRS facts the readers need for known-word highlighting (null when never scheduled). */
data class SavedWordKnowledgeRow(
    val word: String,
    val lemma: String,
    val stabilityDays: Float?,
    val repetitions: Int?,
    val lapses: Int?
)

@Dao
interface SavedVocabularyDao {
    @Query("SELECT w.word AS word, w.lemma AS lemma, s.stabilityDays AS stabilityDays, s.repetitions AS repetitions, s.lapses AS lapses FROM saved_word_senses w LEFT JOIN srs_card_state s ON s.cardId = w.id")
    fun observeKnowledgeRows(): Flow<List<SavedWordKnowledgeRow>>

    @Query("SELECT w.*, s.nextReviewAt FROM saved_word_senses w LEFT JOIN srs_card_state s ON s.cardId = w.id ORDER BY COALESCE(s.nextReviewAt, 0), w.createdAt")
    fun observeWords(): Flow<List<SavedWordReviewItem>>

    /** One-shot read for the session-queue merge (item 23); the observable source stays observeWords(). */
    @Query("SELECT * FROM saved_word_senses ORDER BY createdAt")
    suspend fun getAllOnce(): List<SavedWordSenseEntity>

    @Query("SELECT * FROM saved_word_senses WHERE id = :id")
    suspend fun get(id: String): SavedWordSenseEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWordSenseEntity): Long

    @Query("SELECT * FROM saved_word_senses WHERE senseKey = :key LIMIT 1")
    suspend fun forSense(key: String): SavedWordSenseEntity?

    @Query("DELETE FROM saved_word_senses WHERE id = :id")
    suspend fun deleteWord(id: String)

    @Query("DELETE FROM srs_card_state WHERE cardId = :id")
    suspend fun deleteSchedule(id: String)

    @Transaction
    suspend fun delete(id: String) { deleteSchedule(id); deleteWord(id) }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun schedule(state: SrsCardStateEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertObservation(observation: LearningObservationEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: MasteryEventEntity)

    @Transaction
    suspend fun commitReview(state: SrsCardStateEntity, observation: LearningObservationEntity, event: MasteryEventEntity) {
        schedule(state); insertObservation(observation); insertEvent(event)
    }
}
