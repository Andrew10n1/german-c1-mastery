package com.example.data.backup

import android.content.Context
import com.example.data.local.AppDatabase
import java.io.File

/**
 * Automatic local snapshot (8 Dec 2026): the same unencrypted [SonareBackupFormat] file the manual
 * export writes, kept at `filesDir/backup/sonare-auto.json` (one file, overwritten; the format is a
 * JSON envelope, not a zip). It exists so Android's own cloud backup / device transfer can carry it:
 * backup_rules.xml and data_extraction_rules.xml include ONLY this file. Contents follow [BackupScope],
 * so no Gemini key (sensitive keys are dropped and gemini_credentials is not in scope) and no recordings.
 *
 * Safety rule: nothing is written while the first-run flag says the welcome was never completed.
 * On a reinstall the restored auto file must survive until the learner chooses restore or fresh start;
 * a snapshot of the empty new install would otherwise overwrite it.
 */
object AutoBackup {
    const val DIR = "backup"
    const val FILE_NAME = "sonare-auto.json"
    const val MIN_INTERVAL_MS = 20L * 60 * 60 * 1000

    fun file(context: Context): File = File(File(context.applicationContext.filesDir, DIR), FILE_NAME)

    /** True once the learner has passed the welcome (or restored a backup, which marks it done). */
    fun isSetupDone(context: Context): Boolean =
        context.applicationContext.getSharedPreferences("sonare_first_run", Context.MODE_PRIVATE)
            .getBoolean("welcome_completed", false)

    /** A snapshot is waiting AND this install has not been set up yet: offer the restore. */
    fun hasRestorableSnapshot(context: Context): Boolean {
        val f = file(context)
        return !isSetupDone(context) && f.isFile && f.length() > 0
    }

    // Bug sweep 12 Dec 2026 (BA-10): "Alle Lerndaten löschen" deletes the snapshot, but a snapshot export already in
    // flight renamed its file into place afterwards, so the wiped data came back and was offered on reinstall. Each
    // delete bumps an epoch; a write only lands if no delete happened since it started. Delete and the final rename
    // share one lock so they cannot interleave.
    private val swapLock = Any()
    @Volatile private var wipeEpoch = 0L

    fun delete(context: Context) {
        synchronized(swapLock) {
            wipeEpoch++
            file(context).delete()
        }
    }

    /** Writes the snapshot if setup is done and the last one is older than [MIN_INTERVAL_MS]. Returns true if written. */
    suspend fun writeIfDue(context: Context, db: AppDatabase, appVersion: String, nowMs: Long): Boolean {
        if (!isSetupDone(context)) return false
        val target = file(context)
        if (target.isFile && nowMs - target.lastModified() in 0 until MIN_INTERVAL_MS) return false
        val startedEpoch = wipeEpoch
        val bytes = LearnerDataBackup(context, db).export(null, "auto", appVersion, nowMs)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "$FILE_NAME.tmp")
        tmp.writeBytes(bytes)
        synchronized(swapLock) {
            if (wipeEpoch != startedEpoch || !isSetupDone(context)) {
                tmp.delete()
                return false
            }
            if (!tmp.renameTo(target)) {
                target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.delete()
                    return false
                }
            }
        }
        return true
    }
}
