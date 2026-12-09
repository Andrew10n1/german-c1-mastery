package com.example.ui.screens

import android.content.Context
import com.example.domain.engine.SessionLength

/**
 * The learner's last session-length choice ("5 Min" / "Standard" / "Lang"), in its own tiny SharedPreferences file
 * (8 Dec 2026). One string, no learner evidence. Device-local on purpose: it is a one-tap preference, not progress, so
 * like [ExerciseFeedbackPrefs] it stays out of the Sonare backup (backup_rules.xml is include-only) and out of
 * BackupScope (no schema change). "Alle Lerndaten löschen" resets it.
 */
internal object SessionLengthPrefs {
    const val FILE = "sonare_session_length"
    private const val KEY = "length_v1"

    fun load(context: Context): SessionLength = runCatching {
        SessionLength.fromId(
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        )
    }.getOrDefault(SessionLength.STANDARD)

    fun save(context: Context, length: SessionLength) {
        runCatching {
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putString(KEY, length.id).apply()
        }
    }
}
