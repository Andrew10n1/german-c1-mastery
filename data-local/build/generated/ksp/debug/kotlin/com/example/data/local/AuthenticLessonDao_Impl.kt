package com.example.`data`.local

import androidx.collection.ArrayMap
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndex
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.getTotalChangedRows
import androidx.room.util.performInTransactionSuspending
import androidx.room.util.performSuspending
import androidx.room.util.recursiveFetchArrayMap
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AuthenticLessonDao_Impl(
  __db: RoomDatabase,
) : AuthenticLessonDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAuthenticLessonEntity: EntityInsertAdapter<AuthenticLessonEntity>

  private val __insertAdapterOfAuthenticLessonStageEntity:
      EntityInsertAdapter<AuthenticLessonStageEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAuthenticLessonEntity = object :
        EntityInsertAdapter<AuthenticLessonEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `authentic_lessons` (`lessonId`,`resourceId`,`epochDay`,`learnerFingerprint`,`sourceTitle`,`sourceUrl`,`provenance`,`generationState`,`generationError`,`validatedPayloadJson`,`createdAt`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AuthenticLessonEntity) {
        statement.bindText(1, entity.lessonId)
        statement.bindText(2, entity.resourceId)
        statement.bindLong(3, entity.epochDay)
        statement.bindText(4, entity.learnerFingerprint)
        statement.bindText(5, entity.sourceTitle)
        statement.bindText(6, entity.sourceUrl)
        statement.bindText(7, entity.provenance)
        statement.bindText(8, entity.generationState)
        val _tmpGenerationError: String? = entity.generationError
        if (_tmpGenerationError == null) {
          statement.bindNull(9)
        } else {
          statement.bindText(9, _tmpGenerationError)
        }
        statement.bindText(10, entity.validatedPayloadJson)
        statement.bindLong(11, entity.createdAt)
        statement.bindLong(12, entity.updatedAt)
      }
    }
    this.__insertAdapterOfAuthenticLessonStageEntity = object :
        EntityInsertAdapter<AuthenticLessonStageEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `authentic_lesson_stages` (`stageId`,`lessonId`,`ordinal`,`skillId`,`estimatedMinutes`,`status`,`payloadJson`,`evidenceObservationId`,`completedAt`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AuthenticLessonStageEntity) {
        statement.bindText(1, entity.stageId)
        statement.bindText(2, entity.lessonId)
        statement.bindLong(3, entity.ordinal.toLong())
        statement.bindText(4, entity.skillId)
        statement.bindLong(5, entity.estimatedMinutes.toLong())
        statement.bindText(6, entity.status)
        statement.bindText(7, entity.payloadJson)
        val _tmpEvidenceObservationId: String? = entity.evidenceObservationId
        if (_tmpEvidenceObservationId == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpEvidenceObservationId)
        }
        val _tmpCompletedAt: Long? = entity.completedAt
        if (_tmpCompletedAt == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpCompletedAt)
        }
      }
    }
  }

  public override suspend fun insertLesson(lesson: AuthenticLessonEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfAuthenticLessonEntity.insertAndReturnId(_connection,
        lesson)
    _result
  }

  public override suspend fun insertStages(stages: List<AuthenticLessonStageEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAuthenticLessonStageEntity.insert(_connection, stages)
  }

  public override suspend fun replaceStagesForJourneyVersion(
    lessonId: String,
    replacement: List<AuthenticLessonStageEntity>,
    state: String,
    error: String?,
    payload: String,
    now: Long,
  ): Unit = performInTransactionSuspending(__db) {
    super@AuthenticLessonDao_Impl.replaceStagesForJourneyVersion(lessonId, replacement, state,
        error, payload, now)
  }

  public override suspend fun ensureLesson(lesson: AuthenticLessonEntity,
      stages: List<AuthenticLessonStageEntity>): AuthenticLessonEntity =
      performInTransactionSuspending(__db) {
    super@AuthenticLessonDao_Impl.ensureLesson(lesson, stages)
  }

  public override suspend fun publishGenerated(
    lessonId: String,
    payload: String,
    stagePayloads: Map<String, String>,
    now: Long,
  ): Unit = performInTransactionSuspending(__db) {
    super@AuthenticLessonDao_Impl.publishGenerated(lessonId, payload, stagePayloads, now)
  }

  public override suspend fun activateNext(lessonId: String, stageId: String):
      AuthenticLessonStageEntity? = performInTransactionSuspending(__db) {
    super@AuthenticLessonDao_Impl.activateNext(lessonId, stageId)
  }

  public override suspend fun completeNext(
    lessonId: String,
    stageId: String,
    observationId: String,
    now: Long,
  ): Boolean = performInTransactionSuspending(__db) {
    super@AuthenticLessonDao_Impl.completeNext(lessonId, stageId, observationId, now)
  }

  public override fun observeLessons(): Flow<List<AuthenticLessonEntity>> {
    val _sql: String = "SELECT * FROM authentic_lessons ORDER BY epochDay DESC"
    return createFlow(__db, false, arrayOf("authentic_lessons")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfResourceId: Int = getColumnIndexOrThrow(_stmt, "resourceId")
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfLearnerFingerprint: Int = getColumnIndexOrThrow(_stmt,
            "learnerFingerprint")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfGenerationState: Int = getColumnIndexOrThrow(_stmt, "generationState")
        val _columnIndexOfGenerationError: Int = getColumnIndexOrThrow(_stmt, "generationError")
        val _columnIndexOfValidatedPayloadJson: Int = getColumnIndexOrThrow(_stmt,
            "validatedPayloadJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<AuthenticLessonEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AuthenticLessonEntity
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpResourceId: String
          _tmpResourceId = _stmt.getText(_columnIndexOfResourceId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpLearnerFingerprint: String
          _tmpLearnerFingerprint = _stmt.getText(_columnIndexOfLearnerFingerprint)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpGenerationState: String
          _tmpGenerationState = _stmt.getText(_columnIndexOfGenerationState)
          val _tmpGenerationError: String?
          if (_stmt.isNull(_columnIndexOfGenerationError)) {
            _tmpGenerationError = null
          } else {
            _tmpGenerationError = _stmt.getText(_columnIndexOfGenerationError)
          }
          val _tmpValidatedPayloadJson: String
          _tmpValidatedPayloadJson = _stmt.getText(_columnIndexOfValidatedPayloadJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              AuthenticLessonEntity(_tmpLessonId,_tmpResourceId,_tmpEpochDay,_tmpLearnerFingerprint,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpGenerationState,_tmpGenerationError,_tmpValidatedPayloadJson,_tmpCreatedAt,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeStages(): Flow<List<AuthenticLessonStageEntity>> {
    val _sql: String = "SELECT * FROM authentic_lesson_stages ORDER BY lessonId, ordinal"
    return createFlow(__db, false, arrayOf("authentic_lesson_stages")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfStageId: Int = getColumnIndexOrThrow(_stmt, "stageId")
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfOrdinal: Int = getColumnIndexOrThrow(_stmt, "ordinal")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfEstimatedMinutes: Int = getColumnIndexOrThrow(_stmt, "estimatedMinutes")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfEvidenceObservationId: Int = getColumnIndexOrThrow(_stmt,
            "evidenceObservationId")
        val _columnIndexOfCompletedAt: Int = getColumnIndexOrThrow(_stmt, "completedAt")
        val _result: MutableList<AuthenticLessonStageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AuthenticLessonStageEntity
          val _tmpStageId: String
          _tmpStageId = _stmt.getText(_columnIndexOfStageId)
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpOrdinal: Int
          _tmpOrdinal = _stmt.getLong(_columnIndexOfOrdinal).toInt()
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpEstimatedMinutes: Int
          _tmpEstimatedMinutes = _stmt.getLong(_columnIndexOfEstimatedMinutes).toInt()
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpEvidenceObservationId: String?
          if (_stmt.isNull(_columnIndexOfEvidenceObservationId)) {
            _tmpEvidenceObservationId = null
          } else {
            _tmpEvidenceObservationId = _stmt.getText(_columnIndexOfEvidenceObservationId)
          }
          val _tmpCompletedAt: Long?
          if (_stmt.isNull(_columnIndexOfCompletedAt)) {
            _tmpCompletedAt = null
          } else {
            _tmpCompletedAt = _stmt.getLong(_columnIndexOfCompletedAt)
          }
          _item =
              AuthenticLessonStageEntity(_tmpStageId,_tmpLessonId,_tmpOrdinal,_tmpSkillId,_tmpEstimatedMinutes,_tmpStatus,_tmpPayloadJson,_tmpEvidenceObservationId,_tmpCompletedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun forDay(epochDay: Long): AuthenticLessonEntity? {
    val _sql: String = "SELECT * FROM authentic_lessons WHERE epochDay = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, epochDay)
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfResourceId: Int = getColumnIndexOrThrow(_stmt, "resourceId")
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfLearnerFingerprint: Int = getColumnIndexOrThrow(_stmt,
            "learnerFingerprint")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfGenerationState: Int = getColumnIndexOrThrow(_stmt, "generationState")
        val _columnIndexOfGenerationError: Int = getColumnIndexOrThrow(_stmt, "generationError")
        val _columnIndexOfValidatedPayloadJson: Int = getColumnIndexOrThrow(_stmt,
            "validatedPayloadJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: AuthenticLessonEntity?
        if (_stmt.step()) {
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpResourceId: String
          _tmpResourceId = _stmt.getText(_columnIndexOfResourceId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpLearnerFingerprint: String
          _tmpLearnerFingerprint = _stmt.getText(_columnIndexOfLearnerFingerprint)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpGenerationState: String
          _tmpGenerationState = _stmt.getText(_columnIndexOfGenerationState)
          val _tmpGenerationError: String?
          if (_stmt.isNull(_columnIndexOfGenerationError)) {
            _tmpGenerationError = null
          } else {
            _tmpGenerationError = _stmt.getText(_columnIndexOfGenerationError)
          }
          val _tmpValidatedPayloadJson: String
          _tmpValidatedPayloadJson = _stmt.getText(_columnIndexOfValidatedPayloadJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              AuthenticLessonEntity(_tmpLessonId,_tmpResourceId,_tmpEpochDay,_tmpLearnerFingerprint,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpGenerationState,_tmpGenerationError,_tmpValidatedPayloadJson,_tmpCreatedAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(lessonId: String): AuthenticLessonEntity? {
    val _sql: String = "SELECT * FROM authentic_lessons WHERE lessonId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, lessonId)
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfResourceId: Int = getColumnIndexOrThrow(_stmt, "resourceId")
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfLearnerFingerprint: Int = getColumnIndexOrThrow(_stmt,
            "learnerFingerprint")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfGenerationState: Int = getColumnIndexOrThrow(_stmt, "generationState")
        val _columnIndexOfGenerationError: Int = getColumnIndexOrThrow(_stmt, "generationError")
        val _columnIndexOfValidatedPayloadJson: Int = getColumnIndexOrThrow(_stmt,
            "validatedPayloadJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: AuthenticLessonEntity?
        if (_stmt.step()) {
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpResourceId: String
          _tmpResourceId = _stmt.getText(_columnIndexOfResourceId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpLearnerFingerprint: String
          _tmpLearnerFingerprint = _stmt.getText(_columnIndexOfLearnerFingerprint)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpGenerationState: String
          _tmpGenerationState = _stmt.getText(_columnIndexOfGenerationState)
          val _tmpGenerationError: String?
          if (_stmt.isNull(_columnIndexOfGenerationError)) {
            _tmpGenerationError = null
          } else {
            _tmpGenerationError = _stmt.getText(_columnIndexOfGenerationError)
          }
          val _tmpValidatedPayloadJson: String
          _tmpValidatedPayloadJson = _stmt.getText(_columnIndexOfValidatedPayloadJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              AuthenticLessonEntity(_tmpLessonId,_tmpResourceId,_tmpEpochDay,_tmpLearnerFingerprint,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpGenerationState,_tmpGenerationError,_tmpValidatedPayloadJson,_tmpCreatedAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun stages(lessonId: String): List<AuthenticLessonStageEntity> {
    val _sql: String = "SELECT * FROM authentic_lesson_stages WHERE lessonId = ? ORDER BY ordinal"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, lessonId)
        val _columnIndexOfStageId: Int = getColumnIndexOrThrow(_stmt, "stageId")
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfOrdinal: Int = getColumnIndexOrThrow(_stmt, "ordinal")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfEstimatedMinutes: Int = getColumnIndexOrThrow(_stmt, "estimatedMinutes")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfEvidenceObservationId: Int = getColumnIndexOrThrow(_stmt,
            "evidenceObservationId")
        val _columnIndexOfCompletedAt: Int = getColumnIndexOrThrow(_stmt, "completedAt")
        val _result: MutableList<AuthenticLessonStageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AuthenticLessonStageEntity
          val _tmpStageId: String
          _tmpStageId = _stmt.getText(_columnIndexOfStageId)
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpOrdinal: Int
          _tmpOrdinal = _stmt.getLong(_columnIndexOfOrdinal).toInt()
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpEstimatedMinutes: Int
          _tmpEstimatedMinutes = _stmt.getLong(_columnIndexOfEstimatedMinutes).toInt()
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpEvidenceObservationId: String?
          if (_stmt.isNull(_columnIndexOfEvidenceObservationId)) {
            _tmpEvidenceObservationId = null
          } else {
            _tmpEvidenceObservationId = _stmt.getText(_columnIndexOfEvidenceObservationId)
          }
          val _tmpCompletedAt: Long?
          if (_stmt.isNull(_columnIndexOfCompletedAt)) {
            _tmpCompletedAt = null
          } else {
            _tmpCompletedAt = _stmt.getLong(_columnIndexOfCompletedAt)
          }
          _item =
              AuthenticLessonStageEntity(_tmpStageId,_tmpLessonId,_tmpOrdinal,_tmpSkillId,_tmpEstimatedMinutes,_tmpStatus,_tmpPayloadJson,_tmpEvidenceObservationId,_tmpCompletedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun withStages(lessonId: String): LessonWithStages? {
    val _sql: String = "SELECT * FROM authentic_lessons WHERE lessonId = ? LIMIT 1"
    return performSuspending(__db, true, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, lessonId)
        val _columnIndexOfLessonId: Int = getColumnIndexOrThrow(_stmt, "lessonId")
        val _columnIndexOfResourceId: Int = getColumnIndexOrThrow(_stmt, "resourceId")
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfLearnerFingerprint: Int = getColumnIndexOrThrow(_stmt,
            "learnerFingerprint")
        val _columnIndexOfSourceTitle: Int = getColumnIndexOrThrow(_stmt, "sourceTitle")
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfGenerationState: Int = getColumnIndexOrThrow(_stmt, "generationState")
        val _columnIndexOfGenerationError: Int = getColumnIndexOrThrow(_stmt, "generationError")
        val _columnIndexOfValidatedPayloadJson: Int = getColumnIndexOrThrow(_stmt,
            "validatedPayloadJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _collectionStages: ArrayMap<String, MutableList<AuthenticLessonStageEntity>> =
            ArrayMap<String, MutableList<AuthenticLessonStageEntity>>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfLessonId)
          if (!_collectionStages.containsKey(_tmpKey)) {
            _collectionStages.put(_tmpKey, mutableListOf())
          }
        }
        _stmt.reset()
        __fetchRelationshipauthenticLessonStagesAscomExampleDataLocalAuthenticLessonStageEntity(_connection,
            _collectionStages)
        val _result: LessonWithStages?
        if (_stmt.step()) {
          val _tmpLesson: AuthenticLessonEntity
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpResourceId: String
          _tmpResourceId = _stmt.getText(_columnIndexOfResourceId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpLearnerFingerprint: String
          _tmpLearnerFingerprint = _stmt.getText(_columnIndexOfLearnerFingerprint)
          val _tmpSourceTitle: String
          _tmpSourceTitle = _stmt.getText(_columnIndexOfSourceTitle)
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpGenerationState: String
          _tmpGenerationState = _stmt.getText(_columnIndexOfGenerationState)
          val _tmpGenerationError: String?
          if (_stmt.isNull(_columnIndexOfGenerationError)) {
            _tmpGenerationError = null
          } else {
            _tmpGenerationError = _stmt.getText(_columnIndexOfGenerationError)
          }
          val _tmpValidatedPayloadJson: String
          _tmpValidatedPayloadJson = _stmt.getText(_columnIndexOfValidatedPayloadJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _tmpLesson =
              AuthenticLessonEntity(_tmpLessonId,_tmpResourceId,_tmpEpochDay,_tmpLearnerFingerprint,_tmpSourceTitle,_tmpSourceUrl,_tmpProvenance,_tmpGenerationState,_tmpGenerationError,_tmpValidatedPayloadJson,_tmpCreatedAt,_tmpUpdatedAt)
          val _tmpStagesCollection: MutableList<AuthenticLessonStageEntity>
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfLessonId)
          _tmpStagesCollection = _collectionStages.getValue(_tmpKey_1)
          _result = LessonWithStages(_tmpLesson,_tmpStagesCollection)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun evidence(observationId: String): LearningObservationEntity? {
    val _sql: String = "SELECT * FROM learning_observations WHERE observationId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, observationId)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: LearningObservationEntity?
        if (_stmt.step()) {
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _result =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteStagesForLesson(lessonId: String) {
    val _sql: String = "DELETE FROM authentic_lesson_stages WHERE lessonId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, lessonId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateJourneyVersion(
    lessonId: String,
    state: String,
    error: String?,
    payload: String,
    now: Long,
  ) {
    val _sql: String =
        "UPDATE authentic_lessons SET generationState = ?, generationError = ?, validatedPayloadJson = ?, updatedAt = ? WHERE lessonId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, state)
        _argIndex = 2
        if (error == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, error)
        }
        _argIndex = 3
        _stmt.bindText(_argIndex, payload)
        _argIndex = 4
        _stmt.bindLong(_argIndex, now)
        _argIndex = 5
        _stmt.bindText(_argIndex, lessonId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun expireAbandonedGeneration(before: Long): Int {
    val _sql: String =
        "UPDATE authentic_lessons SET generationState = 'FAILED', generationError = 'Assembly interrupted; original tasks retained' WHERE generationState = 'RUNNING' AND updatedAt < ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, before)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun claimGeneration(lessonId: String, now: Long): Int {
    val _sql: String =
        "UPDATE authentic_lessons SET generationState = 'RUNNING', updatedAt = ? WHERE lessonId = ? AND generationState = 'NOT_REQUESTED'"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        _argIndex = 2
        _stmt.bindText(_argIndex, lessonId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun finishGeneration(
    lessonId: String,
    state: String,
    error: String?,
    payload: String,
    now: Long,
  ): Int {
    val _sql: String =
        "UPDATE authentic_lessons SET generationState = ?, generationError = ?, validatedPayloadJson = ?, updatedAt = ? WHERE lessonId = ? AND generationState = 'RUNNING'"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, state)
        _argIndex = 2
        if (error == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, error)
        }
        _argIndex = 3
        _stmt.bindText(_argIndex, payload)
        _argIndex = 4
        _stmt.bindLong(_argIndex, now)
        _argIndex = 5
        _stmt.bindText(_argIndex, lessonId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updatePendingPayload(stageId: String, payload: String) {
    val _sql: String =
        "UPDATE authentic_lesson_stages SET payloadJson = ? WHERE stageId = ? AND status = 'PENDING'"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, payload)
        _argIndex = 2
        _stmt.bindText(_argIndex, stageId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun activate(stageId: String) {
    val _sql: String =
        "UPDATE authentic_lesson_stages SET status = 'ACTIVE' WHERE stageId = ? AND status = 'PENDING'"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, stageId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun markCompleted(
    stageId: String,
    observationId: String,
    now: Long,
  ): Int {
    val _sql: String =
        "UPDATE authentic_lesson_stages SET status = 'COMPLETED', evidenceObservationId = ?, completedAt = ? WHERE stageId = ? AND status IN ('PENDING', 'ACTIVE')"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, observationId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, now)
        _argIndex = 3
        _stmt.bindText(_argIndex, stageId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  private
      fun __fetchRelationshipauthenticLessonStagesAscomExampleDataLocalAuthenticLessonStageEntity(_connection: SQLiteConnection,
      _map: ArrayMap<String, MutableList<AuthenticLessonStageEntity>>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, true) { _tmpMap ->
        __fetchRelationshipauthenticLessonStagesAscomExampleDataLocalAuthenticLessonStageEntity(_connection,
            _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `stageId`,`lessonId`,`ordinal`,`skillId`,`estimatedMinutes`,`status`,`payloadJson`,`evidenceObservationId`,`completedAt` FROM `authentic_lesson_stages` WHERE `lessonId` IN (")
    val _inputSize: Int = __mapKeySet.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    val _stmt: SQLiteStatement = _connection.prepare(_sql)
    var _argIndex: Int = 1
    for (_item: String in __mapKeySet) {
      _stmt.bindText(_argIndex, _item)
      _argIndex++
    }
    try {
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "lessonId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfStageId: Int = 0
      val _columnIndexOfLessonId: Int = 1
      val _columnIndexOfOrdinal: Int = 2
      val _columnIndexOfSkillId: Int = 3
      val _columnIndexOfEstimatedMinutes: Int = 4
      val _columnIndexOfStatus: Int = 5
      val _columnIndexOfPayloadJson: Int = 6
      val _columnIndexOfEvidenceObservationId: Int = 7
      val _columnIndexOfCompletedAt: Int = 8
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        val _tmpRelation: MutableList<AuthenticLessonStageEntity>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: AuthenticLessonStageEntity
          val _tmpStageId: String
          _tmpStageId = _stmt.getText(_columnIndexOfStageId)
          val _tmpLessonId: String
          _tmpLessonId = _stmt.getText(_columnIndexOfLessonId)
          val _tmpOrdinal: Int
          _tmpOrdinal = _stmt.getLong(_columnIndexOfOrdinal).toInt()
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpEstimatedMinutes: Int
          _tmpEstimatedMinutes = _stmt.getLong(_columnIndexOfEstimatedMinutes).toInt()
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpEvidenceObservationId: String?
          if (_stmt.isNull(_columnIndexOfEvidenceObservationId)) {
            _tmpEvidenceObservationId = null
          } else {
            _tmpEvidenceObservationId = _stmt.getText(_columnIndexOfEvidenceObservationId)
          }
          val _tmpCompletedAt: Long?
          if (_stmt.isNull(_columnIndexOfCompletedAt)) {
            _tmpCompletedAt = null
          } else {
            _tmpCompletedAt = _stmt.getLong(_columnIndexOfCompletedAt)
          }
          _item_1 =
              AuthenticLessonStageEntity(_tmpStageId,_tmpLessonId,_tmpOrdinal,_tmpSkillId,_tmpEstimatedMinutes,_tmpStatus,_tmpPayloadJson,_tmpEvidenceObservationId,_tmpCompletedAt)
          _tmpRelation.add(_item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
