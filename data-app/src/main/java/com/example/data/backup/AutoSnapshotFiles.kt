package com.example.data.backup

import java.io.File
import java.io.IOException

/** One process owns the automatic snapshot. Collection happens outside this gate. */
internal class AutoSnapshotFiles {
    private val lock = Any()
    private var wipeEpoch = 0L

    fun beginWrite(): Long = synchronized(lock) { wipeEpoch }

    fun delete(target: File) = synchronized(lock) {
        // Invalidate a collection in flight even if either removal then fails.
        wipeEpoch++
        val targetRemoved = remove(target)
        val stagingRemoved = remove(staging(target))
        if (!targetRemoved || !stagingRemoved) throw IOException("Could not remove the local automatic snapshot")
    }

    fun publish(target: File, epoch: Long, bytes: ByteArray, stillAllowed: () -> Boolean): Boolean = synchronized(lock) {
        // An export started before a wipe must not create either the snapshot or staging data.
        if (epoch != wipeEpoch || !stillAllowed()) return@synchronized false
        val temp = staging(target)
        target.parentFile?.mkdirs()
        try {
            temp.writeBytes(bytes)
            // Same-directory replacement on Android's app-private filesystem. Never unlink a good
            // previous snapshot to retry a failed rename.
            temp.renameTo(target)
        } finally {
            if (!remove(temp)) throw IOException("Could not remove temporary automatic snapshot data")
        }
    }

    private fun staging(target: File) = File(target.parentFile, "${target.name}.tmp")
    private fun remove(file: File): Boolean = !file.exists() || file.delete() || !file.exists()
}
