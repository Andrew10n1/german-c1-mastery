package com.example

import android.content.Context
import androidx.core.content.edit
import java.util.concurrent.ConcurrentHashMap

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
    KNOWN_WEAKNESSES(
        key = "known_weaknesses",
        title = "Bekannte Schwächen",
        description = "Grammatik fällig: Konnektoren (Verbstellung), Umgangssprache und Funktionsverbgefüge stehen von Anfang an in der Warteschlange, nicht erst nach Fehlern im Journal.",
        defaultOn = true
    ),
    SPEECH_COVERAGE(
        key = "speech_coverage",
        title = "Verstehen und Nachsprechen",
        description = "Check-in und Fortschritt: eine Zeile mit der Transkript-Abdeckung deiner Nachsprech-Versuche, mit Spanne (keine Ausspracheevidenz).",
        defaultOn = false
    ),
    SCHNELL_HOEREN(
        key = "schnell_hoeren",
        title = "Schnell-Hören",
        description = "Entdecken > Podcasts: schnelle Stellen echter Talk-Podcasts, nach gemessenem Tempo sortiert, als Diktat (Whisper-Transkript, modellgeschätzt).",
        defaultOn = true
    ),
    ECHTES_TEMPO_STEP(
        key = "echtes_tempo_step",
        title = "Echtes Tempo im Tagesplan",
        description = "Ein Schritt im Tagesplan: ein echter Podcast-Clip im Originaltempo, drei Zeilen nachsprechen. Erscheint, wenn Hören oder Sprechen deine Lücke ist (Text maschinell transkribiert, modellgeschätzt).",
        defaultOn = false
    ),
    CLIP_QUESTIONS(
        key = "clip_questions",
        title = "Fragen zu Hörclips",
        description = "KI-Entwürfe aus dem Transkript des Clips. Der Netzdienst bleibt gesperrt, solange die kostenlose Nutzung nicht bestätigt ist.",
        defaultOn = false
    ),
    NEED_BASED_CONTENT(
        key = "need_based_content",
        title = "Bedarfsorientierte Texte",
        description = "Text des Tages: fällige Grammatikmuster zählen beim Ranking mit, und die Hintergrund-Suche holt zuerst Quellen aus deiner produktiven Zone.",
        defaultOn = false
    ),
}

/**
 * Feature switches. Reads are cheap and safe from any thread. Values are plain memory, not Compose snapshot state
 * (a global snapshot write from a test thread left Compose tests in the same JVM never idle), so a screen picks up
 * a changed switch the next time it is composed, e.g. when it is opened again. Values on disk are device-local (own prefs file, outside
 * the backup because backup_rules.xml is include-only) and are not learner data, so "Alle Lerndaten löschen"
 * leaves them alone. Without [init] (unit tests, previews) every feature has its [Feature.defaultOn].
 */
object FeatureFlags {
    const val FILE = "sonare_feature_flags"
    private const val KEY_UNLOCKED = "hidden_section_unlocked"

    private val values = ConcurrentHashMap<Feature, Boolean>()
    @Volatile private var unlocked = false

    /** Loads stored switches. Called once from [GermanC1App.onCreate]; safe to call again. */
    fun init(context: Context) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            Feature.entries.forEach { feature ->
                if (prefs.contains(feature.key)) values[feature] = prefs.getBoolean(feature.key, feature.defaultOn)
            }
            unlocked = prefs.getBoolean(KEY_UNLOCKED, false)
        }
    }

    fun isEnabled(feature: Feature): Boolean = values[feature] ?: feature.defaultOn

    /** Changes a switch and stores it on the device (the hidden settings section uses this). */
    fun set(context: Context, feature: Feature, on: Boolean) {
        values[feature] = on
        runCatching {
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit { putBoolean(feature.key, on) }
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
    fun hiddenSectionUnlocked(): Boolean = unlocked

    fun unlockHiddenSection(context: Context) {
        unlocked = true
        runCatching {
            context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit { putBoolean(KEY_UNLOCKED, true) }
        }
    }
}
