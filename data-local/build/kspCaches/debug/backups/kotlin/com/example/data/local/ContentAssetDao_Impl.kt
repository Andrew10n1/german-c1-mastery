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
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ContentAssetDao_Impl(
  __db: RoomDatabase,
) : ContentAssetDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfContentAssetEntity: EntityInsertAdapter<ContentAssetEntity>

  private val __insertAdapterOfContentAssetUsageEntity: EntityInsertAdapter<ContentAssetUsageEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfContentAssetEntity = object : EntityInsertAdapter<ContentAssetEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `content_assets` (`sourceUrl`,`assetId`,`kind`,`title`,`sourceName`,`stage`,`extractionJson`,`objectivesJson`,`tasksJson`,`validationJson`,`qualityScore`,`qualityState`,`usageCount`,`lastUsedAt`,`discoveredAt`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ContentAssetEntity) {
        statement.bindText(1, entity.sourceUrl)
        statement.bindText(2, entity.assetId)
        statement.bindText(3, entity.kind)
        statement.bindText(4, entity.title)
        statement.bindText(5, entity.sourceName)
        statement.bindText(6, entity.stage)
        statement.bindText(7, entity.extractionJson)
        statement.bindText(8, entity.objectivesJson)
        statement.bindText(9, entity.tasksJson)
        statement.bindText(10, entity.validationJson)
        statement.bindLong(11, entity.qualityScore.toLong())
        statement.bindText(12, entity.qualityState)
        statement.bindLong(13, entity.usageCount.toLong())
        statement.bindLong(14, entity.lastUsedAt)
        statement.bindLong(15, entity.discoveredAt)
        statement.bindLong(16, entity.updatedAt)
      }
    }
    this.__insertAdapterOfContentAssetUsageEntity = object :
        EntityInsertAdapter<ContentAssetUsageEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `content_asset_usages` (`usageId`,`assetId`,`epochDay`,`sessionKind`,`usedAt`) VALUES (nullif(?, 0),?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ContentAssetUsageEntity) {
        statement.bindLong(1, entity.usageId)
        statement.bindText(2, entity.assetId)
        statement.bindLong(3, entity.epochDay)
        statement.bindText(4, entity.sessionKind)
        statement.bindLong(5, entity.usedAt)
      }
    }
  }

  public override suspend fun upsert(asset: ContentAssetEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfContentAssetEntity.insert(_connection, asset)
  }

  public override suspend fun insertUsage(usage: ContentAssetUsageEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfContentAssetUsageEntity.insertAndReturnId(_connection,
        usage)
    _result
  }

  public override suspend fun recordUsage(
    asset: ContentAssetEntity,
    epochDay: Long,
    sessionKind: String,
    now: Long,
  ): Boolean = performInTransactionSuspending(__db) {
    super@ContentAssetDao_Impl.recordUsage(asset, epochDay, sessionKind, now)
  }

  public override fun observeAssets(): Flow<List<ContentAssetEntity>> {
    val _sql: String = "SELECT * FROM content_assets ORDER BY qualityScore DESC, lastUsedAt ASC"
    return createFlow(__db, false, arrayOf("content_assets")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfExtractionJson: Int = getColumnIndexOrThrow(_stmt, "extractionJson")
        val _columnIndexOfObjectivesJson: Int = getColumnIndexOrThrow(_stmt, "objectivesJson")
        val _columnIndexOfTasksJson: Int = getColumnIndexOrThrow(_stmt, "tasksJson")
        val _columnIndexOfValidationJson: Int = getColumnIndexOrThrow(_stmt, "validationJson")
        val _columnIndexOfQualityScore: Int = getColumnIndexOrThrow(_stmt, "qualityScore")
        val _columnIndexOfQualityState: Int = getColumnIndexOrThrow(_stmt, "qualityState")
        val _columnIndexOfUsageCount: Int = getColumnIndexOrThrow(_stmt, "usageCount")
        val _columnIndexOfLastUsedAt: Int = getColumnIndexOrThrow(_stmt, "lastUsedAt")
        val _columnIndexOfDiscoveredAt: Int = getColumnIndexOrThrow(_stmt, "discoveredAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<ContentAssetEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ContentAssetEntity
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpExtractionJson: String
          _tmpExtractionJson = _stmt.getText(_columnIndexOfExtractionJson)
          val _tmpObjectivesJson: String
          _tmpObjectivesJson = _stmt.getText(_columnIndexOfObjectivesJson)
          val _tmpTasksJson: String
          _tmpTasksJson = _stmt.getText(_columnIndexOfTasksJson)
          val _tmpValidationJson: String
          _tmpValidationJson = _stmt.getText(_columnIndexOfValidationJson)
          val _tmpQualityScore: Int
          _tmpQualityScore = _stmt.getLong(_columnIndexOfQualityScore).toInt()
          val _tmpQualityState: String
          _tmpQualityState = _stmt.getText(_columnIndexOfQualityState)
          val _tmpUsageCount: Int
          _tmpUsageCount = _stmt.getLong(_columnIndexOfUsageCount).toInt()
          val _tmpLastUsedAt: Long
          _tmpLastUsedAt = _stmt.getLong(_columnIndexOfLastUsedAt)
          val _tmpDiscoveredAt: Long
          _tmpDiscoveredAt = _stmt.getLong(_columnIndexOfDiscoveredAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              ContentAssetEntity(_tmpSourceUrl,_tmpAssetId,_tmpKind,_tmpTitle,_tmpSourceName,_tmpStage,_tmpExtractionJson,_tmpObjectivesJson,_tmpTasksJson,_tmpValidationJson,_tmpQualityScore,_tmpQualityState,_tmpUsageCount,_tmpLastUsedAt,_tmpDiscoveredAt,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun byUrl(sourceUrl: String): ContentAssetEntity? {
    val _sql: String = "SELECT * FROM content_assets WHERE sourceUrl = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, sourceUrl)
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfExtractionJson: Int = getColumnIndexOrThrow(_stmt, "extractionJson")
        val _columnIndexOfObjectivesJson: Int = getColumnIndexOrThrow(_stmt, "objectivesJson")
        val _columnIndexOfTasksJson: Int = getColumnIndexOrThrow(_stmt, "tasksJson")
        val _columnIndexOfValidationJson: Int = getColumnIndexOrThrow(_stmt, "validationJson")
        val _columnIndexOfQualityScore: Int = getColumnIndexOrThrow(_stmt, "qualityScore")
        val _columnIndexOfQualityState: Int = getColumnIndexOrThrow(_stmt, "qualityState")
        val _columnIndexOfUsageCount: Int = getColumnIndexOrThrow(_stmt, "usageCount")
        val _columnIndexOfLastUsedAt: Int = getColumnIndexOrThrow(_stmt, "lastUsedAt")
        val _columnIndexOfDiscoveredAt: Int = getColumnIndexOrThrow(_stmt, "discoveredAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: ContentAssetEntity?
        if (_stmt.step()) {
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpExtractionJson: String
          _tmpExtractionJson = _stmt.getText(_columnIndexOfExtractionJson)
          val _tmpObjectivesJson: String
          _tmpObjectivesJson = _stmt.getText(_columnIndexOfObjectivesJson)
          val _tmpTasksJson: String
          _tmpTasksJson = _stmt.getText(_columnIndexOfTasksJson)
          val _tmpValidationJson: String
          _tmpValidationJson = _stmt.getText(_columnIndexOfValidationJson)
          val _tmpQualityScore: Int
          _tmpQualityScore = _stmt.getLong(_columnIndexOfQualityScore).toInt()
          val _tmpQualityState: String
          _tmpQualityState = _stmt.getText(_columnIndexOfQualityState)
          val _tmpUsageCount: Int
          _tmpUsageCount = _stmt.getLong(_columnIndexOfUsageCount).toInt()
          val _tmpLastUsedAt: Long
          _tmpLastUsedAt = _stmt.getLong(_columnIndexOfLastUsedAt)
          val _tmpDiscoveredAt: Long
          _tmpDiscoveredAt = _stmt.getLong(_columnIndexOfDiscoveredAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              ContentAssetEntity(_tmpSourceUrl,_tmpAssetId,_tmpKind,_tmpTitle,_tmpSourceName,_tmpStage,_tmpExtractionJson,_tmpObjectivesJson,_tmpTasksJson,_tmpValidationJson,_tmpQualityScore,_tmpQualityState,_tmpUsageCount,_tmpLastUsedAt,_tmpDiscoveredAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun byAssetId(assetId: String): ContentAssetEntity? {
    val _sql: String = "SELECT * FROM content_assets WHERE assetId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, assetId)
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfExtractionJson: Int = getColumnIndexOrThrow(_stmt, "extractionJson")
        val _columnIndexOfObjectivesJson: Int = getColumnIndexOrThrow(_stmt, "objectivesJson")
        val _columnIndexOfTasksJson: Int = getColumnIndexOrThrow(_stmt, "tasksJson")
        val _columnIndexOfValidationJson: Int = getColumnIndexOrThrow(_stmt, "validationJson")
        val _columnIndexOfQualityScore: Int = getColumnIndexOrThrow(_stmt, "qualityScore")
        val _columnIndexOfQualityState: Int = getColumnIndexOrThrow(_stmt, "qualityState")
        val _columnIndexOfUsageCount: Int = getColumnIndexOrThrow(_stmt, "usageCount")
        val _columnIndexOfLastUsedAt: Int = getColumnIndexOrThrow(_stmt, "lastUsedAt")
        val _columnIndexOfDiscoveredAt: Int = getColumnIndexOrThrow(_stmt, "discoveredAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: ContentAssetEntity?
        if (_stmt.step()) {
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpExtractionJson: String
          _tmpExtractionJson = _stmt.getText(_columnIndexOfExtractionJson)
          val _tmpObjectivesJson: String
          _tmpObjectivesJson = _stmt.getText(_columnIndexOfObjectivesJson)
          val _tmpTasksJson: String
          _tmpTasksJson = _stmt.getText(_columnIndexOfTasksJson)
          val _tmpValidationJson: String
          _tmpValidationJson = _stmt.getText(_columnIndexOfValidationJson)
          val _tmpQualityScore: Int
          _tmpQualityScore = _stmt.getLong(_columnIndexOfQualityScore).toInt()
          val _tmpQualityState: String
          _tmpQualityState = _stmt.getText(_columnIndexOfQualityState)
          val _tmpUsageCount: Int
          _tmpUsageCount = _stmt.getLong(_columnIndexOfUsageCount).toInt()
          val _tmpLastUsedAt: Long
          _tmpLastUsedAt = _stmt.getLong(_columnIndexOfLastUsedAt)
          val _tmpDiscoveredAt: Long
          _tmpDiscoveredAt = _stmt.getLong(_columnIndexOfDiscoveredAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              ContentAssetEntity(_tmpSourceUrl,_tmpAssetId,_tmpKind,_tmpTitle,_tmpSourceName,_tmpStage,_tmpExtractionJson,_tmpObjectivesJson,_tmpTasksJson,_tmpValidationJson,_tmpQualityScore,_tmpQualityState,_tmpUsageCount,_tmpLastUsedAt,_tmpDiscoveredAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun withUsages(assetId: String): AssetWithUsages? {
    val _sql: String = "SELECT * FROM content_assets WHERE assetId = ? LIMIT 1"
    return performSuspending(__db, true, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, assetId)
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfExtractionJson: Int = getColumnIndexOrThrow(_stmt, "extractionJson")
        val _columnIndexOfObjectivesJson: Int = getColumnIndexOrThrow(_stmt, "objectivesJson")
        val _columnIndexOfTasksJson: Int = getColumnIndexOrThrow(_stmt, "tasksJson")
        val _columnIndexOfValidationJson: Int = getColumnIndexOrThrow(_stmt, "validationJson")
        val _columnIndexOfQualityScore: Int = getColumnIndexOrThrow(_stmt, "qualityScore")
        val _columnIndexOfQualityState: Int = getColumnIndexOrThrow(_stmt, "qualityState")
        val _columnIndexOfUsageCount: Int = getColumnIndexOrThrow(_stmt, "usageCount")
        val _columnIndexOfLastUsedAt: Int = getColumnIndexOrThrow(_stmt, "lastUsedAt")
        val _columnIndexOfDiscoveredAt: Int = getColumnIndexOrThrow(_stmt, "discoveredAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _collectionUsages: ArrayMap<String, MutableList<ContentAssetUsageEntity>> =
            ArrayMap<String, MutableList<ContentAssetUsageEntity>>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfAssetId)
          if (!_collectionUsages.containsKey(_tmpKey)) {
            _collectionUsages.put(_tmpKey, mutableListOf())
          }
        }
        _stmt.reset()
        __fetchRelationshipcontentAssetUsagesAscomExampleDataLocalContentAssetUsageEntity(_connection,
            _collectionUsages)
        val _result: AssetWithUsages?
        if (_stmt.step()) {
          val _tmpAsset: ContentAssetEntity
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpExtractionJson: String
          _tmpExtractionJson = _stmt.getText(_columnIndexOfExtractionJson)
          val _tmpObjectivesJson: String
          _tmpObjectivesJson = _stmt.getText(_columnIndexOfObjectivesJson)
          val _tmpTasksJson: String
          _tmpTasksJson = _stmt.getText(_columnIndexOfTasksJson)
          val _tmpValidationJson: String
          _tmpValidationJson = _stmt.getText(_columnIndexOfValidationJson)
          val _tmpQualityScore: Int
          _tmpQualityScore = _stmt.getLong(_columnIndexOfQualityScore).toInt()
          val _tmpQualityState: String
          _tmpQualityState = _stmt.getText(_columnIndexOfQualityState)
          val _tmpUsageCount: Int
          _tmpUsageCount = _stmt.getLong(_columnIndexOfUsageCount).toInt()
          val _tmpLastUsedAt: Long
          _tmpLastUsedAt = _stmt.getLong(_columnIndexOfLastUsedAt)
          val _tmpDiscoveredAt: Long
          _tmpDiscoveredAt = _stmt.getLong(_columnIndexOfDiscoveredAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _tmpAsset =
              ContentAssetEntity(_tmpSourceUrl,_tmpAssetId,_tmpKind,_tmpTitle,_tmpSourceName,_tmpStage,_tmpExtractionJson,_tmpObjectivesJson,_tmpTasksJson,_tmpValidationJson,_tmpQualityScore,_tmpQualityState,_tmpUsageCount,_tmpLastUsedAt,_tmpDiscoveredAt,_tmpUpdatedAt)
          val _tmpUsagesCollection: MutableList<ContentAssetUsageEntity>
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfAssetId)
          _tmpUsagesCollection = _collectionUsages.getValue(_tmpKey_1)
          _result = AssetWithUsages(_tmpAsset,_tmpUsagesCollection)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun reusable(): List<ContentAssetEntity> {
    val _sql: String =
        "SELECT * FROM content_assets WHERE stage = 'READY' AND qualityState = 'APPROVED' ORDER BY lastUsedAt ASC, qualityScore DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceUrl")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfExtractionJson: Int = getColumnIndexOrThrow(_stmt, "extractionJson")
        val _columnIndexOfObjectivesJson: Int = getColumnIndexOrThrow(_stmt, "objectivesJson")
        val _columnIndexOfTasksJson: Int = getColumnIndexOrThrow(_stmt, "tasksJson")
        val _columnIndexOfValidationJson: Int = getColumnIndexOrThrow(_stmt, "validationJson")
        val _columnIndexOfQualityScore: Int = getColumnIndexOrThrow(_stmt, "qualityScore")
        val _columnIndexOfQualityState: Int = getColumnIndexOrThrow(_stmt, "qualityState")
        val _columnIndexOfUsageCount: Int = getColumnIndexOrThrow(_stmt, "usageCount")
        val _columnIndexOfLastUsedAt: Int = getColumnIndexOrThrow(_stmt, "lastUsedAt")
        val _columnIndexOfDiscoveredAt: Int = getColumnIndexOrThrow(_stmt, "discoveredAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<ContentAssetEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ContentAssetEntity
          val _tmpSourceUrl: String
          _tmpSourceUrl = _stmt.getText(_columnIndexOfSourceUrl)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpExtractionJson: String
          _tmpExtractionJson = _stmt.getText(_columnIndexOfExtractionJson)
          val _tmpObjectivesJson: String
          _tmpObjectivesJson = _stmt.getText(_columnIndexOfObjectivesJson)
          val _tmpTasksJson: String
          _tmpTasksJson = _stmt.getText(_columnIndexOfTasksJson)
          val _tmpValidationJson: String
          _tmpValidationJson = _stmt.getText(_columnIndexOfValidationJson)
          val _tmpQualityScore: Int
          _tmpQualityScore = _stmt.getLong(_columnIndexOfQualityScore).toInt()
          val _tmpQualityState: String
          _tmpQualityState = _stmt.getText(_columnIndexOfQualityState)
          val _tmpUsageCount: Int
          _tmpUsageCount = _stmt.getLong(_columnIndexOfUsageCount).toInt()
          val _tmpLastUsedAt: Long
          _tmpLastUsedAt = _stmt.getLong(_columnIndexOfLastUsedAt)
          val _tmpDiscoveredAt: Long
          _tmpDiscoveredAt = _stmt.getLong(_columnIndexOfDiscoveredAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              ContentAssetEntity(_tmpSourceUrl,_tmpAssetId,_tmpKind,_tmpTitle,_tmpSourceName,_tmpStage,_tmpExtractionJson,_tmpObjectivesJson,_tmpTasksJson,_tmpValidationJson,_tmpQualityScore,_tmpQualityState,_tmpUsageCount,_tmpLastUsedAt,_tmpDiscoveredAt,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun usageCountOnDay(assetId: String, epochDay: Long): Int {
    val _sql: String =
        "SELECT COUNT(*) FROM content_asset_usages WHERE assetId = ? AND epochDay = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, assetId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, epochDay)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun usages(): List<ContentAssetUsageEntity> {
    val _sql: String = "SELECT * FROM content_asset_usages ORDER BY usedAt DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUsageId: Int = getColumnIndexOrThrow(_stmt, "usageId")
        val _columnIndexOfAssetId: Int = getColumnIndexOrThrow(_stmt, "assetId")
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfSessionKind: Int = getColumnIndexOrThrow(_stmt, "sessionKind")
        val _columnIndexOfUsedAt: Int = getColumnIndexOrThrow(_stmt, "usedAt")
        val _result: MutableList<ContentAssetUsageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ContentAssetUsageEntity
          val _tmpUsageId: Long
          _tmpUsageId = _stmt.getLong(_columnIndexOfUsageId)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpSessionKind: String
          _tmpSessionKind = _stmt.getText(_columnIndexOfSessionKind)
          val _tmpUsedAt: Long
          _tmpUsedAt = _stmt.getLong(_columnIndexOfUsedAt)
          _item =
              ContentAssetUsageEntity(_tmpUsageId,_tmpAssetId,_tmpEpochDay,_tmpSessionKind,_tmpUsedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun advance(
    sourceUrl: String,
    stage: String,
    extractionJson: String,
    objectivesJson: String,
    tasksJson: String,
    validationJson: String,
    qualityScore: Int,
    qualityState: String,
    now: Long,
  ): Int {
    val _sql: String =
        "UPDATE content_assets SET stage = ?, extractionJson = CASE WHEN ? IN ('EXTRACTED','MAPPED','VALIDATED','READY') THEN ? ELSE extractionJson END, objectivesJson = CASE WHEN ? IN ('MAPPED','VALIDATED','READY') THEN ? ELSE objectivesJson END, tasksJson = CASE WHEN ? IN ('MAPPED','VALIDATED','READY') THEN ? ELSE tasksJson END, validationJson = CASE WHEN ? IN ('VALIDATED','READY') THEN ? ELSE validationJson END, qualityScore = ?, qualityState = ?, updatedAt = ? WHERE sourceUrl = ? AND stage != 'READY' AND CASE stage WHEN 'DISCOVERED' THEN 0 WHEN 'EXTRACTED' THEN 1 WHEN 'MAPPED' THEN 2 WHEN 'VALIDATED' THEN 3 WHEN 'READY' THEN 4 ELSE -1 END <= CASE ? WHEN 'DISCOVERED' THEN 0 WHEN 'EXTRACTED' THEN 1 WHEN 'MAPPED' THEN 2 WHEN 'VALIDATED' THEN 3 WHEN 'READY' THEN 4 ELSE -1 END"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, stage)
        _argIndex = 2
        _stmt.bindText(_argIndex, stage)
        _argIndex = 3
        _stmt.bindText(_argIndex, extractionJson)
        _argIndex = 4
        _stmt.bindText(_argIndex, stage)
        _argIndex = 5
        _stmt.bindText(_argIndex, objectivesJson)
        _argIndex = 6
        _stmt.bindText(_argIndex, stage)
        _argIndex = 7
        _stmt.bindText(_argIndex, tasksJson)
        _argIndex = 8
        _stmt.bindText(_argIndex, stage)
        _argIndex = 9
        _stmt.bindText(_argIndex, validationJson)
        _argIndex = 10
        _stmt.bindLong(_argIndex, qualityScore.toLong())
        _argIndex = 11
        _stmt.bindText(_argIndex, qualityState)
        _argIndex = 12
        _stmt.bindLong(_argIndex, now)
        _argIndex = 13
        _stmt.bindText(_argIndex, sourceUrl)
        _argIndex = 14
        _stmt.bindText(_argIndex, stage)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun touchUsage(assetId: String, now: Long): Int {
    val _sql: String =
        "UPDATE content_assets SET usageCount = usageCount + 1, lastUsedAt = ? WHERE assetId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        _argIndex = 2
        _stmt.bindText(_argIndex, assetId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  private
      fun __fetchRelationshipcontentAssetUsagesAscomExampleDataLocalContentAssetUsageEntity(_connection: SQLiteConnection,
      _map: ArrayMap<String, MutableList<ContentAssetUsageEntity>>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, true) { _tmpMap ->
        __fetchRelationshipcontentAssetUsagesAscomExampleDataLocalContentAssetUsageEntity(_connection,
            _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `usageId`,`assetId`,`epochDay`,`sessionKind`,`usedAt` FROM `content_asset_usages` WHERE `assetId` IN (")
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
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "assetId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfUsageId: Int = 0
      val _columnIndexOfAssetId: Int = 1
      val _columnIndexOfEpochDay: Int = 2
      val _columnIndexOfSessionKind: Int = 3
      val _columnIndexOfUsedAt: Int = 4
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        val _tmpRelation: MutableList<ContentAssetUsageEntity>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: ContentAssetUsageEntity
          val _tmpUsageId: Long
          _tmpUsageId = _stmt.getLong(_columnIndexOfUsageId)
          val _tmpAssetId: String
          _tmpAssetId = _stmt.getText(_columnIndexOfAssetId)
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpSessionKind: String
          _tmpSessionKind = _stmt.getText(_columnIndexOfSessionKind)
          val _tmpUsedAt: Long
          _tmpUsedAt = _stmt.getLong(_columnIndexOfUsedAt)
          _item_1 =
              ContentAssetUsageEntity(_tmpUsageId,_tmpAssetId,_tmpEpochDay,_tmpSessionKind,_tmpUsedAt)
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
