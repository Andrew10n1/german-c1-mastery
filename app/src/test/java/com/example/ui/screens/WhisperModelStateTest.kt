package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class WhisperModelStateTest {
    @Test fun readyWinsOverEverything() =
        assertEquals(WhisperModelState.READY, whisperModelState(ready = true, consent = false, queued = true))

    @Test fun noConsentMeansNoDownloadOffer() =
        assertEquals(WhisperModelState.NEEDS_CONSENT, whisperModelState(ready = false, consent = false, queued = false))

    @Test fun consentWithoutTapOffersTheButtonAndNothingIsQueued() =
        assertEquals(WhisperModelState.OFFER, whisperModelState(ready = false, consent = true, queued = false))

    @Test fun afterTheTapItIsQueued() =
        assertEquals(WhisperModelState.QUEUED, whisperModelState(ready = false, consent = true, queued = true))
}
