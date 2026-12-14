package com.example

import com.example.domain.engine.ListeningTime
import com.example.domain.engine.SpeechCoverageStore
import java.io.File
import kotlin.concurrent.thread

/** Optional local transcript-coverage history, separate from immediate speaking feedback. */
internal object SpeechCoverageRecording {
    fun record(filesDir: File, source: String, heard: Int, total: Int) {
        if (!FeatureFlags.isEnabled(Feature.SPEECH_COVERAGE)) return
        val now = System.currentTimeMillis()
        // The speech effect restarts when the attempt is disarmed; persist outside that effect.
        thread(name = "speech-coverage") { appendIfEnabled(filesDir, source, heard, total, now) }
    }

    internal fun appendIfEnabled(filesDir: File, source: String, heard: Int, total: Int, now: Long) {
        if (!FeatureFlags.isEnabled(Feature.SPEECH_COVERAGE)) return
        runCatching { SpeechCoverageStore(ListeningTime.progressDir(filesDir)).append(now, source, heard, total) }
    }
}
