package com.example.ui.components

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.example.domain.engine.PlaybackRecoveryPolicy

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
internal fun Throwable.providerResponseCode(): Int? = generateSequence(this) { it.cause }.take(8)
    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode

/** Stop both Media3's loader retries and URL fallback after the provider throttles. */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
internal class ProviderPlaybackLoadPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long =
        if (PlaybackRecoveryPolicy.isRateLimited(loadErrorInfo.exception.providerResponseCode())) C.TIME_UNSET
        else super.getRetryDelayMsFor(loadErrorInfo)

    override fun getFallbackSelectionFor(
        fallbackOptions: LoadErrorHandlingPolicy.FallbackOptions,
        loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo
    ): LoadErrorHandlingPolicy.FallbackSelection? =
        if (PlaybackRecoveryPolicy.isRateLimited(loadErrorInfo.exception.providerResponseCode())) null
        else super.getFallbackSelectionFor(fallbackOptions, loadErrorInfo)
}
