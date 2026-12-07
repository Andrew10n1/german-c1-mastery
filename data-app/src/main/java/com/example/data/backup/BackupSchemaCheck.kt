package com.example.data.backup

/** One column as SQLite's PRAGMA table_info reports it. */
data class LiveColumn(val name: String, val notNull: Boolean, val hasDefault: Boolean)

/**
 * Decides, before anything is deleted, whether a table dump can be inserted into the live table.
 * Columns the backup has but the table no longer has are skipped; columns the table requires but the
 * backup lacks make the whole import refuse (it would fail halfway otherwise).
 */
object BackupSchemaCheck {

    /** Null when the dump fits, otherwise a short technical reason (logged, not shown to the learner). */
    fun problem(table: String, dump: TableDump, live: List<LiveColumn>): String? {
        if (live.isEmpty()) return "Tabelle $table existiert nicht"
        val have = dump.columns.toSet()
        val missing = live.filter { it.notNull && !it.hasDefault && it.name !in have }.map { it.name }
        return if (missing.isEmpty()) null else "Spalten fehlen in $table: $missing"
    }

    /** Dump column indexes that the live table also has, in dump order. */
    fun usableColumnIndexes(dump: TableDump, live: List<LiveColumn>): List<Int> {
        val names = live.map { it.name }.toSet()
        return dump.columns.indices.filter { dump.columns[it] in names }
    }
}
