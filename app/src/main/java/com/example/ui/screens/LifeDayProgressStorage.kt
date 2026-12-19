package com.example.ui.screens

import android.content.Context
import com.example.domain.lebenstag.LifeDayProgress
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Explicit receipts are written atomically; old preferences remain a navigation-only fallback. */
internal class LifeDayProgressStorage(private val dir: File, private val legacy: (String) -> String? = { null }) {
    private fun target(id: String): File {
        require(id.matches(Regex("[A-Za-z0-9_-]{1,80}")))
        return File(dir, "$id.receipt")
    }

    fun load(id: String): LifeDayProgress = synchronized(lock) {
        val file = target(id)
        if (!file.exists()) LifeDayProgress.decode(legacy(id)) else {
            val raw = file.readText(Charsets.UTF_8)
            LifeDayProgress.decode(raw).also { check(it.encode() == raw) { "Unreadable day receipt" } }
        }
    }

    fun update(id: String, make: (LifeDayProgress) -> LifeDayProgress): LifeDayProgress = synchronized(lock) {
        val file = target(id)
        val next = make(load(id))
        Files.createDirectories(dir.toPath())
        val temp = Files.createTempFile(dir.toPath(), file.name, ".tmp")
        try {
            Files.write(temp, next.encode().toByteArray(Charsets.UTF_8))
            Files.move(temp, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            next
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    companion object {
        private val lock = Any()
        const val DIR = "lebenstag-receipts"
        const val LEGACY_PREFS = "lebenstag_progress"
    }
}

internal fun lifeDayProgressStorage(context: Context): LifeDayProgressStorage {
    val app = context.applicationContext
    val legacy = app.getSharedPreferences(LifeDayProgressStorage.LEGACY_PREFS, Context.MODE_PRIVATE)
    return LifeDayProgressStorage(File(app.filesDir, LifeDayProgressStorage.DIR)) { legacy.getString(it, null) }
}
