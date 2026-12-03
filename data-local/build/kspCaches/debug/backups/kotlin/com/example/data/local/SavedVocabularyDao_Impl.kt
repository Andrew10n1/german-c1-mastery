package com.example.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SavedVocabularyDao_Impl(
  __db: RoomDatabase,
) : SavedVocabularyDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSavedWordSenseEntity: EntityInsertAdapter<SavedWordSenseEntity>

  private val __insertAdapterOfSrsCardStateEntity: EntityInsertAdapter<SrsCardStateEntity>

  private val __insertAdapterOfLearningObservationEntity:
      EntityInsertAdapter<LearningObservationEntity>

  private val __insertAdapterOfMasteryEventEntity: EntityInsertAdapter<MasteryEventEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSavedWordSenseEntity = object :
        EntityInsertAdapter<SavedWordSenseEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `saved_word_senses` (`id`,`senseKey`,`word`,`lemma`,`meaningDe`,`translation`,`targetLanguage`,`registerDe`,`exampleDe`,`contextSentence`,`sourceTitle`,`sourceUrl`,`provenance`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SavedWordSenseEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.senseKey)
        statement.bindText(3, entity.word)
        statement.bindText(4, entity.lemma)
        statement.bindText(5, entity.meaningDe)
        statement.bindText(6, entity.translation)
        statement.bindText(7, entity.targetLanguage)
        statement.bindText(8, entity.registerDe)
        statement.bindText(9, entity.exampleDe)
        statement.bindText(10, entity.contextSentence)
        statement.bindText(11, entity.sourceTitle)
        val _tmpSourceUrl: String? = entity.sourceUrl
        if (_tmpSourceUrl == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpSourceUrl)
        }
        statement.bindText(13, entity.provenance)
        statement.bindLong(14, entity.createdAt)
      }
    }
    this.__insertAdapterOfSrsCardStateEntity = object : EntityInsertAdapter<SrsCardStateEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `srs_card_state` (`cardId`,`stabilityDays`,`difficulty`,`repetitions`,`lapses`,`nextReviewAt`,`lastQuality`,`lastReviewedAt`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SrsCardStateEntity) {
        statement.bindText(1, entity.cardId)
        statement.bindDouble(2, entity.stabilityDays.toDouble())
        statement.bindDouble(3, entity.difficulty.toDouble())
        statement.bindLong(4, entity.repetitions.toLong())
        statement.bindLong(5, entity.lapses.toLong())
        statement.bindLong(6, entity.nextReviewAt)
        statement.bindLong(7, entity.lastQuality.toLong())
        statement.bindLong(8, entity.lastReviewedAt)
      }
    }
    this.__insertAdapterOfLearningObservationEntity = object :
        EntityInsertAdapter<LearningObservationEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `learning_observations` (`observationId`,`sessionId`,`taskType`,`itemVersion`,`pillarId`,`scorePercent`,`dimensionsJson`,`rawEvidenceJson`,`evaluatorVersion`,`confidence`,`isValid`,`validityReason`,`promptId`,`recordingUri`,`createdAt`,`skillId`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: LearningObservationEntity) {
        statement.bindText(1, entity.observationId)
        val _tmpSessionId: String? = entity.sessionId
        if (_tmpSessionId == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpSessionId)
        }
        statement.bindText(3, entity.taskType)
        statement.bindText(4, entity.itemVersion)
        val _tmpPillarId: String? = entity.pillarId
        if (_tmpPillarId == null) {
          statement.bindNull(5)
        } else {
          statement.bindText(5, _tmpPillarId)
        }
        val _tmpScorePercent: Int? = entity.scorePercent
        if (_tmpScorePercent == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpScorePercent.toLong())
        }
        statement.bindText(7, entity.dimensionsJson)
        statement.bindText(8, entity.rawEvidenceJson)
        statement.bindText(9, entity.evaluatorVersion)
        statement.bindDouble(10, entity.confidence.toDouble())
        val _tmp: Int = if (entity.isValid) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        val _tmpValidityReason: String? = entity.validityReason
        if (_tmpValidityReason == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpValidityReason)
        }
        val _tmpPromptId: String? = entity.promptId
        if (_tmpPromptId == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpPromptId)
        }
        val _tmpRecordingUri: String? = entity.recordingUri
        if (_tmpRecordingUri == null) {
          statement.bindNull(14)
        } else {
          statement.bindText(14, _tmpRecordingUri)
        }
        statement.bindLong(15, entity.createdAt)
        val _tmpSkillId: String? = entity.skillId
        if (_tmpSkillId == null) {
          statement.bindNull(16)
        } else {
          statement.bindText(16, _tmpSkillId)
        }
      }
    }
    this.__insertAdapterOfMasteryEventEntity = object : EntityInsertAdapter<MasteryEventEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `mastery_events` (`eventId`,`eventType`,`observationId`,`skillId`,`pillarId`,`scorePercent`,`assisted`,`masteryBefore`,`masteryAfter`,`sigmaBefore`,`sigmaAfter`,`occurredAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MasteryEventEntity) {
        statement.bindText(1, entity.eventId)
        statement.bindText(2, entity.eventType)
        val _tmpObservationId: String? = entity.observationId
        if (_tmpObservationId == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpObservationId)
        }
        val _tmpSkillId: String? = entity.skillId
        if (_tmpSkillId == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpSkillId)
        }
        val _tmpPillarId: String? = entity.pillarId
        if (_tmpPillarId == null) {
          statement.bindNull(5)
        } else {
          statement.bindText(5, _tmpPillarId)
        }
        val _tmpScorePercent: Int? = entity.scorePercent
        if (_tmpScorePercent == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpScorePercent.toLong())
        }
        val _tmp: Int = if (entity.assisted) 1 else 0
        statement.bindLong(7, _tmp.toLong())
        val _tmpMasteryBefore: Float? = entity.masteryBefore
        if (_tmpMasteryBefore == null) {
          statement.bindNull(8)
        } else {
          statement.bindDouble(8, _tmpMasteryBefore.toDouble())
        }
        val _tmpMasteryAfter: Float? = entity.masteryAfter
        if (_tmpMasteryAfter == null) {
          statement.bindNull(9)
        } else {
          statement.bindDouble(9, _tmpMasteryAfter.toDouble())
        }
        val _tmpSigmaBefore: Float? = entity.sigmaBefore
        if (_tmpSigmaBefore == null) {
          statement.bindNull(10)
        } else {
          statement.bindDouble(10, _tmpSigmaBefore.toDouble())
        }
        val _tmpSigmaAfter: Float? = entity.sigmaAfter
        if (_tmpSigmaAfter == null) {
          statement.bindNull(11)
        } else {
          statement.bindDouble(11, _tmpSigmaAfter.toDouble())
        }
        statement.bindLong(12, entity.occurredAt)
      }
    }
  }

  public override suspend fun insert(word: SavedWordSenseEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfSavedWordSenseEntity.insertAndReturnId(_connection, word)
    _result
  }

  public override suspend fun schedule(state: SrsCardStateEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfSrsCardStateEntity.insert(_connection, state)
  }

  public override suspend fun insertObservation(observation: LearningObservationEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfLearningObservationEntity.insert(_connection, observation)
  }

  public override suspend fun insertEvent(event: MasteryEventEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfMasteryEventEntity.insert(_connection, event)
  }

  public override suspend fun delete(id: String): Unit = performInTransactionSuspending(__db) {
    super@SavedVocabularyDao_Impl.delete(id)
  }

  public override suspend fun commitReview(
    state: SrsCardStateEntity,
    observation: LearningObservationEntity,
    event: MasteryEventEntity,
  ): Unit = performInTransactionSuspending(__db) {
    super@SavedVocabularyDao_Impl.commitReview(state, observation, event)
  }

  public override fun observeWords(): Flow<List<SavedWordReviewItem>> {
    val _sql: String =
        "SELECT w.*, s.nextReviewAt FROM saved_word_senses w LEFT JOIN srs_card_state s ON s.cardId = w.id ORDER BY COALESCE(s.nextReviewAt, 0), w.createdAt"
    return createFlow(__db, false, arrayOf("saved_word_senses", "srs_card_state")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfSenseKey: Int = getColumnIndexOrThrow(_stmt, "senseKey")
        val _columnIndexOfWord: Int = getColumnIndexOrThrow(_stmt, "word")
        val _columnIndexOfLemma: Int = getColumnIndexOrThrow(_stmt, "lemma")
        val _columnIndexOfMeaningDe: Int = getColumnIndexOrThrow(_stmt, "meaningDe")
        val _columnIndexOfTranslation: Int = getColumnIndexOrThrow(_stmt, "translation")
        val _columnIndexOfTargetLanguage: Int = getColumnIndexOrThrow(_stmt, "targetLanguage")
        val _columnIndexOfRegisterDe: Int = getColumnIndexOrThrow(_stmt, "registerDe")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfContextSentence: Int = getColumnIndexOrThrow(_stmt, "contextSentence")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfNextReviewAt: Int = getColumnIndexOrThrow(_stmt, "nextReviewAt")
        val _result: MutableList<SavedWordReviewItem> = mutableListOf()
        while (_stmt.step()) {
          val _item: SavedWordReviewItem
          val _tmpNextReviewAt: Long?
          if (_stmt.isNull(_columnIndexOfNextReviewAt)) {
            _tmpNextReviewAt = null
          } else {
            _tmpNextReviewAt = _stmt.getLong(_columnIndexOfNextReviewAt)
          }
          val _tmpWord: SavedWordSenseEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpSenseKey: String
          _tmpSenseKey = _stmt.getText(_columnIndexOfSenseKey)
          val _tmpWord_1: String
          _tmpWord_1 = _stmt.getText(_columnIndexOfWord)
          val _tmpLemma: String
          _tmpLemma = _stmt.getText(_columnIndexOfLemma)
          val _tmpMeaningDe: String
          _tmpMeaningDe = _stmt.getText(_columnIndexOfMeaningDe)
          val _tmpTranslation: String
          _tmpTranslation = _stmt.getText(_columnIndexOfTranslation)
          val _tmpTargetLanguage: String
          _tmpTargetLanguage = _stmt.getText(_columnIndexOfTargetLanguage)
          val _tmpRegisterDe: String
          _tmpRegisterDe = _stmt.getText(_columnIndexOfRegisterDe)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpContextSentence: String
          _tmpContextSentence = _stmt.getText(_columnIndexOfContextSentence)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceUrl)) {
            _tmpSourceUrl = null
          } else {
            _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          }
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _tmpWord =
              SavedWordSenseEntity(_tmpId,_tmpSenseKey,_tmpWord_1,_tmpLemma,_tmpMeaningDe,_tmpTranslation,_tmpTargetLanguage,_tmpRegisterDe,_tmpExampleDe,_tmpContextSentence,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpCreatedAt)
          _item = SavedWordReviewItem(_tmpWord,_tmpNextReviewAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<SavedWordSenseEntity> {
    val _sql: String = "SELECT * FROM saved_word_senses ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfSenseKey: Int = getColumnIndexOrThrow(_stmt, "senseKey")
        val _columnIndexOfWord: Int = getColumnIndexOrThrow(_stmt, "word")
        val _columnIndexOfLemma: Int = getColumnIndexOrThrow(_stmt, "lemma")
        val _columnIndexOfMeaningDe: Int = getColumnIndexOrThrow(_stmt, "meaningDe")
        val _columnIndexOfTranslation: Int = getColumnIndexOrThrow(_stmt, "translation")
        val _columnIndexOfTargetLanguage: Int = getColumnIndexOrThrow(_stmt, "targetLanguage")
        val _columnIndexOfRegisterDe: Int = getColumnIndexOrThrow(_stmt, "registerDe")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfContextSentence: Int = getColumnIndexOrThrow(_stmt, "contextSentence")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SavedWordSenseEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SavedWordSenseEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpSenseKey: String
          _tmpSenseKey = _stmt.getText(_columnIndexOfSenseKey)
          val _tmpWord: String
          _tmpWord = _stmt.getText(_columnIndexOfWord)
          val _tmpLemma: String
          _tmpLemma = _stmt.getText(_columnIndexOfLemma)
          val _tmpMeaningDe: String
          _tmpMeaningDe = _stmt.getText(_columnIndexOfMeaningDe)
          val _tmpTranslation: String
          _tmpTranslation = _stmt.getText(_columnIndexOfTranslation)
          val _tmpTargetLanguage: String
          _tmpTargetLanguage = _stmt.getText(_columnIndexOfTargetLanguage)
          val _tmpRegisterDe: String
          _tmpRegisterDe = _stmt.getText(_columnIndexOfRegisterDe)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpContextSentence: String
          _tmpContextSentence = _stmt.getText(_columnIndexOfContextSentence)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceUrl)) {
            _tmpSourceUrl = null
          } else {
            _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          }
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SavedWordSenseEntity(_tmpId,_tmpSenseKey,_tmpWord,_tmpLemma,_tmpMeaningDe,_tmpTranslation,_tmpTargetLanguage,_tmpRegisterDe,_tmpExampleDe,_tmpContextSentence,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(id: String): SavedWordSenseEntity? {
    val _sql: String = "SELECT * FROM saved_word_senses WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfSenseKey: Int = getColumnIndexOrThrow(_stmt, "senseKey")
        val _columnIndexOfWord: Int = getColumnIndexOrThrow(_stmt, "word")
        val _columnIndexOfLemma: Int = getColumnIndexOrThrow(_stmt, "lemma")
        val _columnIndexOfMeaningDe: Int = getColumnIndexOrThrow(_stmt, "meaningDe")
        val _columnIndexOfTranslation: Int = getColumnIndexOrThrow(_stmt, "translation")
        val _columnIndexOfTargetLanguage: Int = getColumnIndexOrThrow(_stmt, "targetLanguage")
        val _columnIndexOfRegisterDe: Int = getColumnIndexOrThrow(_stmt, "registerDe")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfContextSentence: Int = getColumnIndexOrThrow(_stmt, "contextSentence")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: SavedWordSenseEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpSenseKey: String
          _tmpSenseKey = _stmt.getText(_columnIndexOfSenseKey)
          val _tmpWord: String
          _tmpWord = _stmt.getText(_columnIndexOfWord)
          val _tmpLemma: String
          _tmpLemma = _stmt.getText(_columnIndexOfLemma)
          val _tmpMeaningDe: String
          _tmpMeaningDe = _stmt.getText(_columnIndexOfMeaningDe)
          val _tmpTranslation: String
          _tmpTranslation = _stmt.getText(_columnIndexOfTranslation)
          val _tmpTargetLanguage: String
          _tmpTargetLanguage = _stmt.getText(_columnIndexOfTargetLanguage)
          val _tmpRegisterDe: String
          _tmpRegisterDe = _stmt.getText(_columnIndexOfRegisterDe)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpContextSentence: String
          _tmpContextSentence = _stmt.getText(_columnIndexOfContextSentence)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceUrl)) {
            _tmpSourceUrl = null
          } else {
            _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          }
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              SavedWordSenseEntity(_tmpId,_tmpSenseKey,_tmpWord,_tmpLemma,_tmpMeaningDe,_tmpTranslation,_tmpTargetLanguage,_tmpRegisterDe,_tmpExampleDe,_tmpContextSentence,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun forSense(key: String): SavedWordSenseEntity? {
    val _sql: String = "SELECT * FROM saved_word_senses WHERE senseKey = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, key)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfSenseKey: Int = getColumnIndexOrThrow(_stmt, "senseKey")
        val _columnIndexOfWord: Int = getColumnIndexOrThrow(_stmt, "word")
        val _columnIndexOfLemma: Int = getColumnIndexOrThrow(_stmt, "lemma")
        val _columnIndexOfMeaningDe: Int = getColumnIndexOrThrow(_stmt, "meaningDe")
        val _columnIndexOfTranslation: Int = getColumnIndexOrThrow(_stmt, "translation")
        val _columnIndexOfTargetLanguage: Int = getColumnIndexOrThrow(_stmt, "targetLanguage")
        val _columnIndexOfRegisterDe: Int = getColumnIndexOrThrow(_stmt, "registerDe")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfContextSentence: Int = getColumnIndexOrThrow(_stmt, "contextSentence")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: SavedWordSenseEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpSenseKey: String
          _tmpSenseKey = _stmt.getText(_columnIndexOfSenseKey)
          val _tmpWord: String
          _tmpWord = _stmt.getText(_columnIndexOfWord)
          val _tmpLemma: String
          _tmpLemma = _stmt.getText(_columnIndexOfLemma)
          val _tmpMeaningDe: String
          _tmpMeaningDe = _stmt.getText(_columnIndexOfMeaningDe)
          val _tmpTranslation: String
          _tmpTranslation = _stmt.getText(_columnIndexOfTranslation)
          val _tmpTargetLanguage: String
          _tmpTargetLanguage = _stmt.getText(_columnIndexOfTargetLanguage)
          val _tmpRegisterDe: String
          _tmpRegisterDe = _stmt.getText(_columnIndexOfRegisterDe)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpContextSentence: String
          _tmpContextSentence = _stmt.getText(_columnIndexOfContextSentence)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceUrl)) {
            _tmpSourceUrl = null
          } else {
            _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          }
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              SavedWordSenseEntity(_tmpId,_tmpSenseKey,_tmpWord,_tmpLemma,_tmpMeaningDe,_tmpTranslation,_tmpTargetLanguage,_tmpRegisterDe,_tmpExampleDe,_tmpContextSentence,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteWord(id: String) {
    val _sql: String = "DELETE FROM saved_word_senses WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSchedule(id: String) {
    val _sql: String = "DELETE FROM srs_card_state WHERE cardId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
