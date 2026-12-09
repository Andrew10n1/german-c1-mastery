package com.example.youtube

import android.content.Context

/**
 * Videos that cannot play embedded (IFrame player error 101/150), remembered so they stop
 * getting cards (9 Dec 2026, owner decision: channel videos must play INSIDE the app, so a
 * video that cannot embed must not be offered again). Recorded the first time the player
 * reports the block and kept across restarts. Error 150 can also be YouTube's bot/sign-in
 * check on datacenter IPs, so a listed video is only hidden from lists; [clear] exists for
 * tests and a future reset entry.
 */
object YouTubeEmbedBlocklist {
    private const val PREFS = "yt_embed_blocklist"
    private const val KEY = "ids"

    fun add(context: Context, videoId: String) {
        if (!YouTubeEmbed.isValidId(videoId)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY, emptySet()) ?: emptySet()
        if (videoId in current) return
        prefs.edit().putStringSet(KEY, current + videoId).apply()
    }

    fun isBlocked(context: Context, videoId: String): Boolean =
        videoId in (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()) ?: emptySet())

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
