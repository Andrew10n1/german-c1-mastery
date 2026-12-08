package com.example.data.backup

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * The learner's local profile: a name, optional two-letter initials and the day it was created.
 * Lives only on the device (and in the backup file); there is no account behind it.
 *
 * Stored as three keys in the content DataStore, so "Alle Lerndaten löschen" (which clears that
 * store) removes it, and the backup carries it without extra code. [createdAtMs] == 0 means "not
 * created yet": the profile is created the first time the learner saves a name.
 */
data class LocalProfile(
    val displayName: String = "",
    /** Explicit initials; empty means "derive from [displayName]". */
    val avatarInitials: String = "",
    val createdAtMs: Long = 0L
) {
    val exists: Boolean get() = createdAtMs > 0L

    /** What the avatar circle shows: explicit initials, else derived, else empty. */
    val initials: String
        get() = avatarInitials.ifBlank { initialsOf(displayName) }

    companion object {
        const val KEY_NAME = "profile_display_name"
        const val KEY_INITIALS = "profile_avatar_initials"
        const val KEY_CREATED_AT = "profile_created_at"
        const val MAX_NAME_LENGTH = 40
        const val MAX_INITIALS = 2

        val EMPTY = LocalProfile()

        /** Trim, collapse whitespace, drop control characters, cap the length. */
        fun normalizeName(raw: String): String =
            raw.filter { !it.isISOControl() || it == ' ' }
                .trim()
                .replace(Regex("\\s+"), " ")
                .take(MAX_NAME_LENGTH)
                .trim()

        /** Letters and digits only, upper-cased, at most two. */
        fun normalizeInitials(raw: String): String =
            raw.filter { it.isLetterOrDigit() }.take(MAX_INITIALS).uppercase(Locale.GERMAN)

        /** First letter of the first and the last word; one word gives one letter. */
        fun initialsOf(name: String): String {
            val words = normalizeName(name).split(' ').filter { w -> w.any { it.isLetterOrDigit() } }
            if (words.isEmpty()) return ""
            val first = words.first().first { it.isLetterOrDigit() }
            val last = if (words.size > 1) words.last().first { it.isLetterOrDigit() } else null
            return (first.toString() + (last?.toString() ?: "")).uppercase(Locale.GERMAN)
        }

        /** The profile after the learner saved [name]/[initials]; keeps the original creation day. */
        fun saved(previous: LocalProfile, name: String, initials: String, nowMs: Long): LocalProfile {
            val cleanName = normalizeName(name)
            return LocalProfile(
                displayName = cleanName,
                avatarInitials = normalizeInitials(initials),
                createdAtMs = if (previous.createdAtMs > 0L) previous.createdAtMs else nowMs
            )
        }

        fun fromValues(name: String?, initials: String?, createdAtMs: Long?): LocalProfile {
            val created = createdAtMs ?: 0L
            if (created <= 0L) return EMPTY
            return LocalProfile(
                displayName = normalizeName(name.orEmpty()),
                avatarInitials = normalizeInitials(initials.orEmpty()),
                createdAtMs = created
            )
        }

        /** "7. Dezember 2026", German month names, device time zone unless given. */
        fun formatDate(ms: Long, timeZone: TimeZone = TimeZone.getDefault()): String =
            SimpleDateFormat("d. MMMM yyyy", Locale.GERMAN).apply { this.timeZone = timeZone }.format(Date(ms))

        /** Default file name for the SAF "create document" dialog: sonare-sicherung-2026-12-07.json */
        fun backupFileName(nowMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String =
            "sonare-sicherung-" + SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { this.timeZone = timeZone }.format(Date(nowMs)) + ".json"
    }
}
