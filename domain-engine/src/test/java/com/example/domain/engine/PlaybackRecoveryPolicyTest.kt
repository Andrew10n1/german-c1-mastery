package com.example.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryPolicyTest {

    @Test fun knownProviderRateLimitNeverRebuildsButRangeRejectionStillCan() {
        val badStatus = PlaybackRecoveryPolicy.ERROR_IO_BAD_HTTP_STATUS
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(badStatus, 0, 429))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(badStatus, 1, 429))
        assertTrue(PlaybackRecoveryPolicy.shouldRetryHttpError(badStatus, 0, 416))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(badStatus, 1, 416))
    }

    @Test fun httpRefusalGetsOneRetryOnly() {
        assertTrue(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_BAD_HTTP_STATUS, 0))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_BAD_HTTP_STATUS, 1))
    }

    @Test fun transientNetworkFailuresRetryOnce() {
        assertTrue(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_NETWORK_CONNECTION_FAILED, 0))
        assertTrue(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_NETWORK_CONNECTION_TIMEOUT, 0))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_NETWORK_CONNECTION_FAILED, 1))
    }

    @Test fun nonNetworkErrorsNeverRetry() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(3003, 0)) // decoder init
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(4001, 0)) // extraction
    }

    @Test fun frozenPositionCountsOnlyWhilePlaybackRequested() {
        assertTrue(PlaybackRecoveryPolicy.countsAsStall(true, 3, 1_000L, 1_000L))
        assertFalse(PlaybackRecoveryPolicy.countsAsStall(false, 3, 1_000L, 1_000L)) // learner paused
        assertFalse(PlaybackRecoveryPolicy.countsAsStall(true, PlaybackRecoveryPolicy.PLAYER_STATE_ENDED, 1_000L, 1_000L))
        assertFalse(PlaybackRecoveryPolicy.countsAsStall(true, 3, 2_000L, 1_000L)) // position moved
    }

    @Test fun stallRetryNeedsEnoughFrozenSamplesAndHappensOnce() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetryStall(2, 0))
        assertTrue(PlaybackRecoveryPolicy.shouldRetryStall(PlaybackRecoveryPolicy.STALL_SAMPLES_BEFORE_RETRY, 0))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryStall(PlaybackRecoveryPolicy.STALL_SAMPLES_BEFORE_RETRY, 1))
    }
}
