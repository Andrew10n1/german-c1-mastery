package com.example.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.getTotalChangedRows
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class CachedArticleDao_Impl(
  __db: RoomDatabase,
) : CachedArticleDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCachedArticleBodyEntity: EntityInsertAdapter<CachedArticleBodyEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCachedArticleBodyEntity = object :
        EntityInsertAdapter<CachedArticleBodyEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `cached_article_bodies` (`url`,`title`,`sourceName`,`body`,`noticeDe`,`imageUrl`,`fetchedAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CachedArticleBodyEntity) {
        statement.bindText(1, entity.url)
        statement.bindText(2, entity.title)
        statement.bindText(3, entity.sourceName)
        statement.bindText(4, entity.body)
        statement.bindText(5, entity.noticeDe)
        val _tmpImageUrl: String? = entity.imageUrl
        if (_tmpImageUrl == null) {
          statement.bindNull(6)
        } else {
          statement.bindText(6, _tmpImageUrl)
        }
        statement.bindLong(7, entity.fetchedAt)
      }
    }
  }

  public override suspend fun save(body: CachedArticleBodyEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfCachedArticleBodyEntity.insert(_connection, body)
  }

  public override suspend fun `get`(url: String): CachedArticleBodyEntity? {
    val _sql: String = "SELECT * FROM cached_article_bodies WHERE url = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, url)
        val _columnIndexOfUrl: Int = getColumnIndexOrThrow(_stmt, "url")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfBody: Int = getColumnIndexOrThrow(_stmt, "body")
        val _columnIndexOfNoticeDe: Int = getColumnIndexOrThrow(_stmt, "noticeDe")
        val _columnIndexOfImageUrl: Int = getColumnIndexOrThrow(_stmt, "imageUrl")
        val _columnIndexOfFetchedAt: Int = getColumnIndexOrThrow(_stmt, "fetchedAt")
        val _result: CachedArticleBodyEntity?
        if (_stmt.step()) {
          val _tmpUrl: String
          _tmpUrl = _stmt.getText(_columnIndexOfUrl)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpBody: String
          _tmpBody = _stmt.getText(_columnIndexOfBody)
          val _tmpNoticeDe: String
          _tmpNoticeDe = _stmt.getText(_columnIndexOfNoticeDe)
          val _tmpImageUrl: String?
          if (_stmt.isNull(_columnIndexOfImageUrl)) {
            _tmpImageUrl = null
          } else {
            _tmpImageUrl = _stmt.getText(_columnIndexOfImageUrl)
          }
          val _tmpFetchedAt: Long
          _tmpFetchedAt = _stmt.getLong(_columnIndexOfFetchedAt)
          _result =
              CachedArticleBodyEntity(_tmpUrl,_tmpTitle,_tmpSourceName,_tmpBody,_tmpNoticeDe,_tmpImageUrl,_tmpFetchedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMany(urls: List<String>): List<CachedArticleBodyEntity> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT * FROM cached_article_bodies WHERE url IN (")
    val _inputSize: Int = urls.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: String in urls) {
          _stmt.bindText(_argIndex, _item)
          _argIndex++
        }
        val _columnIndexOfUrl: Int = getColumnIndexOrThrow(_stmt, "url")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfSourceName: Int = getColumnIndexOrThrow(_stmt, "sourceName")
        val _columnIndexOfBody: Int = getColumnIndexOrThrow(_stmt, "body")
        val _columnIndexOfNoticeDe: Int = getColumnIndexOrThrow(_stmt, "noticeDe")
        val _columnIndexOfImageUrl: Int = getColumnIndexOrThrow(_stmt, "imageUrl")
        val _columnIndexOfFetchedAt: Int = getColumnIndexOrThrow(_stmt, "fetchedAt")
        val _result: MutableList<CachedArticleBodyEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: CachedArticleBodyEntity
          val _tmpUrl: String
          _tmpUrl = _stmt.getText(_columnIndexOfUrl)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpSourceName: String
          _tmpSourceName = _stmt.getText(_columnIndexOfSourceName)
          val _tmpBody: String
          _tmpBody = _stmt.getText(_columnIndexOfBody)
          val _tmpNoticeDe: String
          _tmpNoticeDe = _stmt.getText(_columnIndexOfNoticeDe)
          val _tmpImageUrl: String?
          if (_stmt.isNull(_columnIndexOfImageUrl)) {
            _tmpImageUrl = null
          } else {
            _tmpImageUrl = _stmt.getText(_columnIndexOfImageUrl)
          }
          val _tmpFetchedAt: Long
          _tmpFetchedAt = _stmt.getLong(_columnIndexOfFetchedAt)
          _item_1 =
              CachedArticleBodyEntity(_tmpUrl,_tmpTitle,_tmpSourceName,_tmpBody,_tmpNoticeDe,_tmpImageUrl,_tmpFetchedAt)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun cachedUrls(): List<String> {
    val _sql: String = "SELECT url FROM cached_article_bodies ORDER BY fetchedAt DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: MutableList<String> = mutableListOf()
        while (_stmt.step()) {
          val _item: String
          _item = _stmt.getText(0)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun count(): Int {
    val _sql: String = "SELECT COUNT(*) FROM cached_article_bodies"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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

  public override suspend fun pruneOlderThan(cutoffEpochMs: Long): Int {
    val _sql: String = "DELETE FROM cached_article_bodies WHERE fetchedAt < ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, cutoffEpochMs)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun pruneBeyondCap(keep: Int): Int {
    val _sql: String =
        "DELETE FROM cached_article_bodies WHERE url NOT IN (SELECT url FROM cached_article_bodies ORDER BY fetchedAt DESC LIMIT ?)"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, keep.toLong())
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
