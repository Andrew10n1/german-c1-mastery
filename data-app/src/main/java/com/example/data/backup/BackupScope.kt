package com.example.data.backup

/**
 * What a Sonare backup file contains: exactly the learner data that
 * "Alle Lerndaten löschen" (MainViewModel.deleteAllLearnerData) removes, minus the
 * device-local items listed in [DEVICE_LOCAL_NOT_BACKED_UP]. See docs/design/backup-format.md.
 *
 * Pure Kotlin on purpose: every list here is checked against the real wipe by
 * BackupScopeDriftTest, so the two cannot drift apart unnoticed.
 */
object BackupScope {

    /** Bump when the envelope or payload layout changes. Older numbers stay readable via migration. */
    // 3 (12 Dec 2026): optional learner SharedPreferences and the sentence_cards folder (text only).
    const val SCHEMA_VERSION = 3

    const val FORMAT = "sonare-backup"

    /**
     * Room tables in the backup, parents before children (authentic_lessons before
     * authentic_lesson_stages, which has a foreign key). Import deletes in reverse order.
     */
    val ROOM_TABLES: List<String> = listOf(
        "pillar_mastery",
        "error_patterns",
        "controller_config",
        "daily_activity",
        "diagnostic_session_logs",
        "srs_card_state",
        "mistake_ledger",
        "pruned_content",
        "ai_generated_slides",
        "ai_generated_vocab",
        "ai_generated_quiz",
        "repo_unit_progress",
        "assessment_results",
        "speaking_benchmark_ratings",
        "generated_content_versions",
        "adaptive_task_prompts",
        "adaptive_task_evidence",
        "adaptive_learning_tasks",
        "learning_observations",
        "mastery_events",
        "content_gate_results",
        "controller_decision_records",
        "reading_mission_steps",
        "offline_assessment_queue",
        "writing_submissions",
        "saved_word_senses",
        "authentic_lessons",
        "authentic_lesson_stages",
        "content_assets",
        "content_asset_usages",
        "story_arc_progress",
        "discussion_turns"
    )

    /**
     * Tables the wipe clears but the backup deliberately leaves out:
     * speaking_recordings rows point at WAV files that are never backed up (and are excluded from
     * Android's own backup too), and cached_article_bodies is a re-fetchable offline cache.
     */
    val ROOM_TABLES_NOT_BACKED_UP: List<String> = listOf("speaking_recordings", "cached_article_bodies")

    /** Every table the wipe clears. Equals [ROOM_TABLES] + [ROOM_TABLES_NOT_BACKED_UP]. */
    val ROOM_TABLES_WIPED: Set<String> = (ROOM_TABLES + ROOM_TABLES_NOT_BACKED_UP).toSet()

    /** DataStore file names (AppPreferenceStores), all cleared by the wipe or, for the journal, added to it. */
    val DATA_STORES: List<String> = listOf(
        "german_c1_content",
        "german_c1_commander",
        "german_c1_session_progress",
        "german_c1_reader",
        "german_c1_video_playback",
        "german_c1_podcast",
        "vocabulary_production_drafts",
        "german_c1_error_journal"
    )

    /** SharedPreferences files cleared by the wipe. */
    val SHARED_PREFS: List<String> = listOf("flashcards_v1", "sonare_library", "vocab_srs_rollout")

    /**
     * Added in schema 3 (12 Dec 2026, wave 4: nothing lost on a phone change): learner progress that lived in
     * SharedPreferences outside the backup. Level-calibration counters, per-exercise-kind results, texts already read
     * (and reader size), the exercise feedback tallies, and the Hörbuch recency day. OPTIONAL on restore: an older
     * snapshot does not have them, and restoring it leaves what the device holds untouched.
     */
    val OPTIONAL_SHARED_PREFS: List<String> = listOf(
        "sonare_level_calibration",
        "sonare_exercise_kind_stats",
        "sonare_reading_state",
        "sonare_exercise_feedback",
        "hoerbuch_recency"
    )

    /** Every SharedPreferences file a payload may carry. */
    val ALL_SHARED_PREFS: List<String> = SHARED_PREFS + OPTIONAL_SHARED_PREFS

    /** Directories under filesDir, flat (no sub-folders). */
    val FILE_DIRS: List<String> = listOf("fsrs")

    /**
     * Directories added in schema 2 (9 Dec 2026): listening minutes + level history (`progress`) and the learner's own
     * texts (`my-sources`). OPTIONAL on restore: a schema-1 snapshot does not have them, and restoring it must leave
     * whatever the device holds untouched instead of rejecting the file or wiping them.
     */
    val OPTIONAL_FILE_DIRS: List<String> = listOf("progress", "my-sources", SENTENCE_CARDS_DIR)

    /**
     * Saved sentence cards (schema 3). Only the card text (`*.json`) is backed up; the `.m4a` clips can be large and
     * the card falls back to the original stream when its clip is missing.
     */
    const val SENTENCE_CARDS_DIR = "sentence_cards"

    /** Whether a file inside a backed-up directory belongs in the backup. */
    fun includesFile(dir: String, name: String): Boolean = dir != SENTENCE_CARDS_DIR || name.endsWith(".json")

    /** Everything a payload may carry. */
    val ALL_FILE_DIRS: List<String> = FILE_DIRS + OPTIONAL_FILE_DIRS

    /** Wiped but not backed up: audio, caches, installed packs, telemetry. */
    val DEVICE_LOCAL_NOT_BACKED_UP: List<String> = listOf(
        "filesDir/speaking-recordings",
        "cacheDir/gemini_studio_wav",
        "cacheDir/rss_feeds",
        "cacheDir/learning_resource_feeds",
        "filesDir/content-drops",
        "cacheDir/content-drops",
        "filesDir/diagnostics",
        // 9 Dec 2026 (BA-04): raw AI feedback replies quote the learner's own text.
        "filesDir/own_text_feedback",
        // 11 Dec 2026 (engine audit 5): crash stack traces can quote learner text; wiped, never backed up.
        "filesDir/crash-reports"
    )

    /** Never in a backup, wherever it appears: keys, tokens and similar. */
    private val SENSITIVE_KEY = Regex("(api[_-]?key|secret|token|password|passwort|credential|bearer|private[_-]?key)", RegexOption.IGNORE_CASE)

    /**
     * Reader keys end in the article URL (`ReaderPrefs`: bm_/notes_/scrollpos_ + URL). A URL that merely contains
     * "token" or "passwort" must not make the learner's note, bookmark or scroll position vanish (BA-03).
     * Only these exact prefixes are exempt; every other key is still screened by name.
     */
    private val URL_KEYED_PREFIXES = listOf("bm_", "notes_", "scrollpos_")

    fun isSensitiveKey(name: String): Boolean {
        if (URL_KEYED_PREFIXES.any { name.startsWith(it) }) return false
        return SENSITIVE_KEY.containsMatchIn(name)
    }

    private val IDENTIFIER = Regex("^[A-Za-z_][A-Za-z0-9_]{0,63}$")
    private val FILE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$")

    fun isSafeIdentifier(name: String): Boolean = IDENTIFIER.matches(name)

    /** Flat file name inside a backed-up directory: no separators, no dot-dot, no leading dot. */
    fun isSafeFileName(name: String): Boolean = FILE_NAME.matches(name) && !name.contains("..")

    /** Temp files from atomic writers are never part of a backup. */
    fun isTransientFile(name: String): Boolean = name.endsWith(".tmp") || name.endsWith(".import-tmp")

    const val MAX_FILE_BYTES = 16 * 1024 * 1024
    const val MAX_BACKUP_FILE_BYTES = 128 * 1024 * 1024
    const val MAX_UNCOMPRESSED_BYTES = 256L * 1024 * 1024
}
