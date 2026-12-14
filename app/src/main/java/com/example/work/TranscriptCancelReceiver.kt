package com.example.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * "Abbrechen" action of the transcription notification. Stops the work and throws away the partial state
 * (audio + text so far) through [PodcastTranscriptWorker.cancelByUser]. Not exported.
 */
class TranscriptCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val url = intent.getStringExtra(EXTRA_AUDIO_URL)?.takeIf { it.isNotBlank() } ?: return
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            try { PodcastTranscriptWorker.cancelByUser(app, url) } finally { pending.finish() }
        }.start()
    }

    companion object {
        const val EXTRA_AUDIO_URL = "audioUrl"
    }
}
