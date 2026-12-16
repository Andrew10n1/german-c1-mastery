package com.example.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryPolicyTest {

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

    @Test fun rateLimitNeverGetsAnAutomaticRetryEvenWithBudgetRemaining() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_BAD_HTTP_STATUS, 0, 429))
        assertTrue(PlaybackRecoveryPolicy.shouldRetryHttpError(PlaybackRecoveryPolicy.ERROR_IO_BAD_HTTP_STATUS, 0, 416))
    }

    @Test fun frozenPositionAfterTerminalErrorIsNotAStallEvenWithPlayIntent() {
        assertFalse(PlaybackRecoveryPolicy.countsAsStall(true, 1, 1_000L, 1_000L, hasPlayerError = true))
    }

    @Test fun stallRetryNeedsEnoughFrozenSamplesAndHappensOnce() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetryStall(2, 0))
        assertTrue(PlaybackRecoveryPolicy.shouldRetryStall(PlaybackRecoveryPolicy.STALL_SAMPLES_BEFORE_RETRY, 0))
        assertFalse(PlaybackRecoveryPolicy.shouldRetryStall(PlaybackRecoveryPolicy.STALL_SAMPLES_BEFORE_RETRY, 1))
    }
}
