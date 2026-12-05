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
internal fun playAssetAudio(context: Context, assetPath: String): MediaPlayer? {
    var mp: MediaPlayer? = null
    return try {
        context.assets.openFd(assetPath).use { fd ->
            mp = MediaPlayer().apply {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                setOnErrorListener { player, _, _ -> runCatching { player.release() }; true }
                prepare()
                start()
            }
        }
        mp
    } catch (_: Throwable) {
        runCatching { mp?.release() }
        runCatching {
            Toast.makeText(context, "Die Aufnahme lässt sich gerade nicht abspielen.", Toast.LENGTH_SHORT).show()
        }
        null
    }
}
