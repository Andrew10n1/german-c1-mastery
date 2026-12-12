package com.example

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf

/**
 * Every switchable feature in one list (12 Dec 2026). A new feature ships behind an entry here with
 * `defaultOn = false`, merges through the gate switched off, and is turned on later, either by flipping
 * [defaultOn] in a reviewed change or on the device in Profil > Diagnose > "Versteckte Funktionen"
 * (tap the "Diagnose" heading seven times). See docs/HOW-TO-ADD-A-FEATURE.md.
 *
 * [key] is the SharedPreferences key: never rename or reuse one, or a device keeps a stale value.
 */
enum class Feature(val key: String, val title: String, val description: String, val defaultOn: Boolean) {
    EXAMS(
        key = "exams",
        title = "Prüfungen",
        description = "Studio-Kachel „Prüfung“ und Prüfungstraining in Fortschritt (seit 7. Dez. ausgeblendet).",
        defaultOn = false
    ),
}

/**
 * Feature switches. Reads are cheap and safe anywhere; the values live in snapshot state, so a composable that
 * reads [isEnabled] recomposes when the switch changes. Values on disk are device-local (own prefs file, outside
 * the backup because backup_rules.xml is include-only) and are not learner data, so "Alle Lerndaten löschen"
 * leaves them alone. Without [init] (unit tests, previews) every feature has its [Feature.defaultOn].
 */
object FeatureFlags {
    const val FILE = "sonare_feature_flags"
    private const val KEY_UNLOCKED = "hidden_section_unlocked"

    private val values = mutableStateMapOf<Feature, Boolean>()
    private val unlockedState = mutableStateMapOf<String, Boolean>()

    /** Loads stored switches. Called once from [GermanC1App.onCreate]; safe to call again. */
    fun init(context: Context) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            Feature.entries.forEach { feature ->
                if (prefs.contains(feature.key)) values[feature] = prefs.getBoolean(feature.key, feature.defaultOn)
            }
            unlockedState[KEY_UNLOCKED] = prefs.getBoolean(KEY_UNLOCKED, false)
        }
    }

    fun isEnabled(feature: Feature): Boolean = values[feature] ?: feature.defaultOn

    /** Changes a switch and stores it on the device (the hidden settings section uses this). */
    fun set(context: Context, feature: Feature, on: Boolean) {
        values[feature] = on
        runCatching {
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(feature.key, on).apply()
        }
    }

    /** Changes a switch in memory only, for tests and for legacy setters such as [ExamFeature.enabled]. */
    fun override(feature: Feature, on: Boolean) {
        values[feature] = on
    }

    /** Back to [Feature.defaultOn] in memory, for test teardown. Stored values are untouched. */
    fun resetOverrides() {
        values.clear()
    }

    /** Whether the hidden "Versteckte Funktionen" section has been revealed on this device. */
    fun hiddenSectionUnlocked(): Boolean = unlockedState[KEY_UNLOCKED] == true

    fun unlockHiddenSection(context: Context) {
        unlockedState[KEY_UNLOCKED] = true
        runCatching {
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_UNLOCKED, true).apply()
        }
    }
}
