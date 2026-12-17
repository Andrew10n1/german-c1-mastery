package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast

/**
 * Plays one bundled audio file. 5 Dec 2026 audit: the five inline copies of this code
 * (Hören, Goethe-Modelltest x2, Diktat, Satzordnung) leaked the native MediaPlayer
 * when setDataSource or prepare threw, and a missing or broken clip failed silently,
 * so the button seemed dead. This releases the player on failure and tells the learner.
 *
 * Returns the started player, or null when nothing is playing. The caller keeps the
 * result and releases it before the next play and on dispose, as before.
 */
internal fun playAssetAudio(
    context: Context,
    assetPath: String,
    onCompleted: (MediaPlayer) -> Unit = {},
    onPlaybackError: (MediaPlayer) -> Unit = {}
): MediaPlayer? {
    var mp: MediaPlayer? = null
    return try {
        context.assets.openFd(assetPath).use { fd ->
            val player = MediaPlayer()
            mp = player // Own the instance before setDataSource/prepare can throw.
            player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            player.setOnCompletionListener(onCompleted)
            player.setOnErrorListener { failed, _, _ ->
                runCatching { failed.release() }
                onPlaybackError(failed)
                true
            }
            player.prepare()
            player.start()
        }
        mp?.let { AssetAudioPlayback.track(it) }
        mp
    } catch (_: Throwable) {
        runCatching { mp?.release() }
        runCatching {
            Toast.makeText(context, "Die Aufnahme lässt sich gerade nicht abspielen.", Toast.LENGTH_SHORT).show()
        }
        null
    }
}

/**
 * Bug sweep 12 Dec 2026: bundled practice clips (Hören-Übung, Diktat, Satzordnung, Placement) kept playing after the
 * learner left the app, because the screens only release their player when they leave composition. MainActivity
 * pauses the last started clip in onStop. The caller still owns and releases the player; pausing one that was
 * already released throws IllegalStateException, which is ignored.
 */
internal object AssetAudioPlayback {
    @Volatile
    private var active: java.lang.ref.WeakReference<MediaPlayer>? = null

    fun track(player: MediaPlayer) {
        active = java.lang.ref.WeakReference(player)
    }

    fun pauseActive() {
        val player = active?.get() ?: return
        runCatching { if (player.isPlaying) player.pause() }
    }
}
