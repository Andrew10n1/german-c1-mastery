package com.example.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.UUID

/**
 * "Abbrechen" action of the transcription notification. Stops the work and throws away the partial state
 * (audio + text so far) through [PodcastTranscriptWorker.cancel]. Not exported.
 */
class TranscriptCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val url = intent.getStringExtra(EXTRA_AUDIO_URL)?.takeIf { it.isNotBlank() } ?: return
        val id = intent.getStringExtra(EXTRA_WORK_ID)?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: return
        val pending = goAsync()
        PodcastTranscriptWorker.cancel(context.applicationContext, url, id) { pending.finish() }
    }

    companion object {
        const val EXTRA_WORK_ID = "workId"
        const val EXTRA_AUDIO_URL = "audioUrl"
    }
}
