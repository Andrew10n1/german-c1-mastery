package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.SharedPreferencesMigration
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap

/**
 * §32 (amended): preferences live in Jetpack DataStore. Each store keeps its legacy
 * SharedPreferences name for a one-time automatic migration of existing user data;
 * after the first read the old XML file is removed.
 *
 * `gemini_credentials` (GeminiApiKeyStore) deliberately stays on SharedPreferences:
 * it is a security-sensitive, strictly synchronous Keystore-backed store (§38) whose
 * callers (OkHttp interceptor, ProfileScreen error reporting) require synchronous access.
 */
object AppPreferenceStores {
    private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()

    fun get(context: Context, name: String, legacyPrefsName: String): DataStore<Preferences> {
        val app = context.applicationContext
        val file = app.preferencesDataStoreFile(name)
        // Key by resolved path: DataStore must stay a singleton per file. ConcurrentHashMap
        // computeIfAbsent serializes first creation for this key, unlike getOrPut whose
        // initializer may run more than once under contention. The files dir can differ
        // per instrumentation/test environment.
        return stores.computeIfAbsent(file.absolutePath) {
            PreferenceDataStoreFactory.create(
                produceFile = { file },
                // 5 Dec 2026 audit: without a handler a corrupt preferences file made
                // every `.data.collect` in MainViewModel.init throw an uncaught
                // CorruptionException, so the app crashed on each launch. Reset that one
                // store to empty instead (settings revert to defaults).
                corruptionHandler = androidx.datastore.core.handlers.ReplaceFileCorruptionHandler {
                    androidx.datastore.preferences.core.emptyPreferences()
                },
                migrations = listOf(
                    androidx.datastore.preferences.SharedPreferencesMigration(app, legacyPrefsName)
                )
            )
        }
    }
}

val Context.contentDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_content", "german_c1_content_preferences")

val Context.commanderDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_commander", "german_c1_commander_prefs")

val Context.onboardingDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_onboarding", "german_c1_onboarding_prefs")

val Context.sessionProgressDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_session_progress", "german_c1_session_progress")

val Context.readerDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_reader", "german_c1_reader")

/** Deletes reader bookmarks/notes/settings as part of full learner-data deletion. */
suspend fun Context.clearReaderData() {
    readerDataStore.edit { it.clear() }
}

/** Deletes saved podcast moments as part of full learner-data deletion. */
suspend fun Context.clearPodcastData() {
    podcastDataStore.edit { it.clear() }
}

val Context.videoPlaybackDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_video_playback", "german_c1_video_playback")

val Context.podcastDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "german_c1_podcast", "german_c1_podcast")

val Context.draftsDataStore: DataStore<Preferences>
    get() = AppPreferenceStores.get(this, "vocabulary_production_drafts", "vocabulary_production_drafts")

object ContentPrefs {
    val INTEREST_TOPICS = stringSetPreferencesKey("interest_topics")
    val FACHGEBIETE = stringSetPreferencesKey("fachgebiete")
    /** "FIELD_ID:percent" entries, 0-100; absent = default weight. */
    /** "STYLE_ID:percent" entries for Sprachstil, 0-100. */
    val SPRACHSTIL_WEIGHTS = stringSetPreferencesKey("sprachstil_weights")
    val FIELD_SUGGESTED_EPOCH_DAY = longPreferencesKey("fachgebiet_suggested_epoch_day")
    /** Exam date as epoch day; absent = not set. */
    val EXAM_EPOCH_DAY = longPreferencesKey("exam_epoch_day")
    /** App-wide text size scale (0.85-1.4, default 1.0); the reader keeps its own. */
    val APP_TEXT_SCALE = floatPreferencesKey("app_text_scale")
    /** Dial tick sound; default off. */
    val DIAL_TICK_SOUND = booleanPreferencesKey("dial_tick_sound")
    val FACHGEBIET_WEIGHTS = stringSetPreferencesKey("fachgebiet_weights")
    /** Learner's target memory retention for review timing (0.72-0.97, default 0.90). 3 Dec 2026, Instinct. */
    val TARGET_RETENTION = floatPreferencesKey("target_retention")
    val LEARNER_PROFILE = stringPreferencesKey("learner_profile")
    val FEEDBACK_INTENSITY = stringPreferencesKey("feedback_intensity")
    val SPEAKING_INTENSITY = stringPreferencesKey("speaking_intensity")
    val REVIEW_FREQUENCY_DAYS = intPreferencesKey("review_frequency_days")
    val PREFERRED_FORMATS = stringSetPreferencesKey("preferred_formats")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SAVE_RECORDINGS_LOCALLY = booleanPreferencesKey("save_recordings_locally")
    val VOICE_RECORDING_CONSENT = booleanPreferencesKey("voice_recording_consent")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    val QUIET_HOURS_START = intPreferencesKey("quiet_hours_start")
    val QUIET_HOURS_END = intPreferencesKey("quiet_hours_end")
    val SAVED_RESOURCES = stringPreferencesKey("explore_saved_resources_v1")
    val COMPLETED_RESOURCE_URLS = androidx.datastore.preferences.core.stringSetPreferencesKey("explore_completed_resource_urls_v1")
    /** Encoded history of debrief answers (accept/adjust/disagree), newest last. */
    val COACH_FEEDBACK_REQUESTS = stringPreferencesKey("coach_feedback_requests_v1")
    /** Encoded last AI Coach Debrief, so it survives app restarts. */
    val LAST_COACH_DEBRIEF = stringPreferencesKey("coach_last_debrief_v1")
    /** "yyyy-MM-dd:n": plan-block (stint) offset of that day, so a process death resumes at the right block. */
    val STINT_OFFSET_V1 = stringPreferencesKey("stint_offset_v1")
    val LAST_ADVANCED_DEBRIEF = stringPreferencesKey("last_advanced_debrief_v1")
    /** Encoded history of in-app reports for AI-generated content (Play requirement), newest last. */
    val AI_CONTENT_REPORTS = stringPreferencesKey("ai_content_reports_v1")
}

object CommanderPrefs {
    val CMD_ENABLED = booleanPreferencesKey("cmd_enabled")
    val CMD_PILLAR = stringPreferencesKey("cmd_pillar")
    val CMD_BEATS = stringSetPreferencesKey("cmd_beats")
    val CMD_SPEED = floatPreferencesKey("cmd_speed")
    val CMD_DIFF = intPreferencesKey("cmd_diff")
}

object OnboardingPrefs {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
}

object SessionProgressPrefs {
    // Keys without a suffix belong to the Standard length (they predate per-length progress, 12 Dec 2026).
    // Kurz and Lang use the same names with "_quick" / "_long" (see SessionResumePlanner.storageSuffix).
    val EPOCH_DAY = longPreferencesKey("epoch_day")
    val QUEUE_SIGNATURE = stringPreferencesKey("queue_signature")
    val COMPLETED_BEAT_IDS = stringSetPreferencesKey("completed_beat_ids")
    fun epochDay(suffix: String) = longPreferencesKey("epoch_day$suffix")
    fun queueSignature(suffix: String) = stringPreferencesKey("queue_signature$suffix")
    fun completedBeatIds(suffix: String) = stringSetPreferencesKey("completed_beat_ids$suffix")
    fun skippedBeatIds(suffix: String) = stringSetPreferencesKey("skipped_beat_ids$suffix")
    fun startedAt(suffix: String) = longPreferencesKey("started_at$suffix")
    /** Navigation-only skipped beat IDs. Skips never grant learning evidence. */
    val SKIPPED_BEAT_IDS = stringSetPreferencesKey("skipped_beat_ids")
    /** Widget-facing: "completed/total" beats of today's session, e.g. "3/7". */
    val TODAY_PHASE_PROGRESS = stringPreferencesKey("today_phase_progress")
    /** Goal haptic (11 Dec 2026): the epoch day the goal-reached buzz last fired, so it fires once a day. */
    val GOAL_HAPTIC_EPOCH_DAY = longPreferencesKey("goal_haptic_epoch_day")
}

object ReaderPrefs {
    fun bookmark(articleKey: String) = booleanPreferencesKey("bm_$articleKey")
    fun notes(articleKey: String) = stringPreferencesKey("notes_$articleKey")
    val immersive = booleanPreferencesKey("reader_immersive")
    /** Paper mode (29 Nov 2026): light reading for the article reader only, persisted across articles. */
    val paperMode = booleanPreferencesKey("reader_paper_mode")
    /** User-selected article text scale, shared across reading sessions. */
    val textScale = floatPreferencesKey("reader_text_scale")
    /** Reader typeface choice (1 Dec 2026, owner refs): "spectral" (serif,
     *  default), "jakarta" or "grotesk". */
    val fontFamily = stringPreferencesKey("reader_font_family")
    /** Reader line-height multiplier (1 Dec 2026, owner refs): 0.95-1.4. */
    val lineHeightScale = floatPreferencesKey("reader_line_height_scale")
    /** Reader dim level (1 Dec 2026, owner refs): 0.0-0.6 black overlay alpha. */
    val dimLevel = floatPreferencesKey("reader_dim_level")
    /** Last scroll offset per article (30 Nov 2026, Instinct): re-opening an
     *  article returns the learner to the line where they stopped reading. */
    fun scrollPosition(articleKey: String) = intPreferencesKey("scrollpos_$articleKey")
}

/** Playback positions are keyed by a collision-resistant digest of resource identity. */
object VideoPlaybackPrefs {
    fun positionKey(resourceKey: String) =
        longPreferencesKey("video_pos_sha256_${resourceKey.sha256Hex()}")

    /** Previous releases used String.hashCode(); keep a read fallback for existing users. */
    fun legacyPositionKey(resourceKey: String) =
        longPreferencesKey("video_pos_${resourceKey.hashCode().toUInt().toString(16)}")

    // D24 (29 Nov 2026): data.first() throws on a corrupt store (e.g. a
    // torn write on process kill), so every reader degraded to a throw
    // instead of its default. The standard DataStore corruption handling —
    // catch and emit emptyPreferences() — makes a corrupt store read as
    // "no values yet" (0 / null / "") instead of crashing the caller.
    suspend fun read(dataStore: DataStore<Preferences>, resourceKey: String): Long {
        val currentKey = positionKey(resourceKey)
        val values = dataStore.data.catch { emit(emptyPreferences()) }.first()
        return values[currentKey] ?: values[legacyPositionKey(resourceKey)] ?: 0L
    }

    suspend fun write(dataStore: DataStore<Preferences>, resourceKey: String, positionMs: Long) {
        dataStore.edit { it[positionKey(resourceKey)] = positionMs.coerceAtLeast(0L) }
    }

    private fun String.sha256Hex(): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
}

/** One saved listening moment per episode: position + the cue spoken there. */
data class PodcastSavedMoment(
    val positionMs: Long,
    val cueText: String,
    val savedAtMs: Long
)

/** A saved moment is episode + position + spoken cue — not a bookmark of the whole episode. */
object PodcastMomentPrefs {
    fun positionKey(episodeKey: String) =
        longPreferencesKey("pod_moment_pos_sha256_${episodeKey.sha256Hex()}")

    fun textKey(episodeKey: String) =
        stringPreferencesKey("pod_moment_text_sha256_${episodeKey.sha256Hex()}")

    fun savedAtKey(episodeKey: String) =
        longPreferencesKey("pod_moment_at_sha256_${episodeKey.sha256Hex()}")

    // D24 (29 Nov 2026): see VideoPlaybackPrefs.read — a corrupt store now
    // reads as "no saved moment" instead of throwing.
    suspend fun read(dataStore: DataStore<Preferences>, episodeKey: String): PodcastSavedMoment? {
        val values = dataStore.data.catch { emit(emptyPreferences()) }.first()
        val positionMs = values[positionKey(episodeKey)] ?: return null
        return PodcastSavedMoment(
            positionMs = positionMs,
            cueText = values[textKey(episodeKey)].orEmpty(),
            savedAtMs = values[savedAtKey(episodeKey)] ?: 0L
        )
    }

    suspend fun write(
        dataStore: DataStore<Preferences>,
        episodeKey: String,
        positionMs: Long,
        cueText: String
    ) {
        dataStore.edit {
            it[positionKey(episodeKey)] = positionMs.coerceAtLeast(0L)
            it[textKey(episodeKey)] = cueText
            it[savedAtKey(episodeKey)] = System.currentTimeMillis()
        }
    }

    private fun String.sha256Hex(): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
}

/** Last listening position per episode (30 Nov 2026, Instinct): reopening an
 *  episode resumes where the learner stopped, across restarts. Keys share the
 *  corruption-safe sha256 scheme of PodcastMomentPrefs. */
object PodcastPlaybackPrefs {
    fun positionKey(audioUrl: String) =
        longPreferencesKey("pod_resume_pos_sha256_${audioUrl.sha256Hex()}")

    suspend fun read(dataStore: DataStore<Preferences>, audioUrl: String): Long {
        val values = dataStore.data.catch { emit(emptyPreferences()) }.first()
        return values[positionKey(audioUrl)] ?: 0L
    }

    suspend fun write(dataStore: DataStore<Preferences>, audioUrl: String, positionMs: Long) {
        dataStore.edit { it[positionKey(audioUrl)] = positionMs.coerceAtLeast(0L) }
    }

    private fun String.sha256Hex(): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
}

/**
 * Playback speed, one value per user (8 Dec 2026): chosen once, applied to every episode. Since 9 Dec 2026 the
 * Hörbuch, Nachsprechen and session players share this same value and step list.
 */
object PodcastSpeedPrefs {
    const val MIN = 0.75f
    const val MAX = 1.5f
    val STEPS: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    private val key = floatPreferencesKey("pod_playback_speed")

    /** Missing or NaN reads as normal speed (1.0); out-of-range values clamp to the nearest bound. */
    fun sanitize(value: Float?): Float = when {
        value == null || value.isNaN() -> 1.0f
        else -> value.coerceIn(MIN, MAX)
    }

    /** "0,75×", "1×", "1,25×", "1,5×" (German decimal comma); the one label every audio player shows. */
    fun label(speed: Float): String {
        val whole = speed.toInt()
        return (if (speed == whole.toFloat()) "$whole" else speed.toString().replace('.', ',')) + "×"
    }

    /** Next step in [STEPS] after [current], wrapping to the slowest; unknown values go to 1.0. */
    fun nextStep(current: Float): Float {
        val i = STEPS.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
        return if (i < 0) 1.0f else STEPS[(i + 1) % STEPS.size]
    }

    suspend fun read(dataStore: DataStore<Preferences>): Float =
        sanitize(dataStore.data.catch { emit(emptyPreferences()) }.first()[key])

    suspend fun write(dataStore: DataStore<Preferences>, speed: Float) {
        dataStore.edit { it[key] = sanitize(speed) }
    }
}

object DraftPrefs {
    fun seen(cardId: String) = longPreferencesKey("seen:$cardId")

    // D24 (29 Nov 2026): see VideoPlaybackPrefs.read — a corrupt store now
    // reads as "never seen" / "no draft" instead of throwing.
    suspend fun readSeen(dataStore: DataStore<Preferences>, cardId: String): Long =
        dataStore.data.catch { emit(emptyPreferences()) }.first()[seen(cardId)] ?: 0L

    suspend fun writeSeen(dataStore: DataStore<Preferences>, cardId: String, timestamp: Long) {
        dataStore.edit { it[seen(cardId)] = timestamp }
    }

    suspend fun readDraft(dataStore: DataStore<Preferences>, key: String): String =
        dataStore.data.catch { emit(emptyPreferences()) }.first()[stringPreferencesKey(key)] ?: ""

    suspend fun writeDraft(dataStore: DataStore<Preferences>, key: String, value: String) {
        dataStore.edit { it[stringPreferencesKey(key)] = value }
    }
}
