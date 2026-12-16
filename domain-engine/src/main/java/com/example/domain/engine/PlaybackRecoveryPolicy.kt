package com.example.domain.engine

/**
 * Bounded automatic recovery for publisher stream failures (16 Dec 2026).
 *
 * Two real failure shapes from the RC walk evidence: a host refuses the stream
 * outright (upload.wikimedia.org answering HTTP 416 to the range probe, a
 * recurring rc_verdict NOTE) and a healthy-looking decoder silently freezing
 * without any error (run 49716286876 attempt 1: position stuck at 0:01 with a
 * clean decoder init). Each gets ONE automatic rebuild with resume; after that
 * the honest unavailable state stands. No loop, no new flags, no retries while
 * the learner paused the clip.
 *
 * The numeric codes mirror androidx.media3 (1.11.1)
 * PlaybackException.ERROR_CODE_IO_* and Player.STATE_ENDED so this stays a pure
 * Kotlin policy without a media3 dependency; the player passes the real media3
 * values straight through.
 */
object PlaybackRecoveryPolicy {
    const val MAX_AUTOMATIC_RETRIES = 1
    const val STALL_SAMPLE_MS = 2_000L
    const val STALL_SAMPLES_BEFORE_RETRY = 3

    const val ERROR_IO_NETWORK_CONNECTION_FAILED = 2001
    const val ERROR_IO_NETWORK_CONNECTION_TIMEOUT = 2002
    const val ERROR_IO_BAD_HTTP_STATUS = 2004
    const val PLAYER_STATE_ENDED = 4

    fun isRateLimited(httpStatus: Int?): Boolean = httpStatus == 429

    /** One automatic retry for a refused or failed fetch; never for a second failure. */
    fun shouldRetryHttpError(errorCode: Int, httpRetriesSoFar: Int, httpStatus: Int? = null): Boolean =
        !isRateLimited(httpStatus) && httpRetriesSoFar < MAX_AUTOMATIC_RETRIES && when (errorCode) {
            ERROR_IO_NETWORK_CONNECTION_FAILED,
            ERROR_IO_NETWORK_CONNECTION_TIMEOUT,
            ERROR_IO_BAD_HTTP_STATUS -> true
            else -> false
        }

    /**
     * A sample only counts as stalled while playback was requested (a learner pause is
     * not a stall), the player has not ended, and the position did not move.
     */
    fun countsAsStall(
        playWhenReady: Boolean, playbackState: Int, positionMs: Long, previousPositionMs: Long, hasPlayerError: Boolean = false
    ): Boolean =
        !hasPlayerError && playWhenReady && playbackState != PLAYER_STATE_ENDED && positionMs == previousPositionMs

    /** One automatic retry after [STALL_SAMPLES_BEFORE_RETRY] consecutive frozen samples. */
    fun shouldRetryStall(consecutiveStalls: Int, stallRetriesSoFar: Int): Boolean =
        stallRetriesSoFar < MAX_AUTOMATIC_RETRIES && consecutiveStalls >= STALL_SAMPLES_BEFORE_RETRY
}
