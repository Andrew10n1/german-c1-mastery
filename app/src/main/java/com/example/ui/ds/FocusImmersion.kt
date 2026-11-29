@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.ui.ds

import android.content.Context
import android.media.audiofx.Visualizer
import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.reducedDuration
import kotlin.math.sqrt

/**
 * Shared-element scopes for the anchor morph (artwork from the daily anchor
 * card grows into the session-stage header). Both scopes flow through
 * CompositionLocals so screens stay signature-stable; [anchorMorph] degrades
 * to a no-op when either scope is absent or reduced motion is on.
 */
val LocalSharedTransitionScope = androidx.compose.runtime.compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = androidx.compose.runtime.compositionLocalOf<AnimatedVisibilityScope?> { null }

@androidx.compose.animation.ExperimentalSharedTransitionApi
@Composable
fun Modifier.anchorMorph(key: String): Modifier {
    val shared = LocalSharedTransitionScope.current
    val navScope = LocalNavAnimatedVisibilityScope.current
    val reduced = LocalReducedMotion.current
    if (shared == null || navScope == null || reduced) return this
    return with(shared) {
        this@anchorMorph.sharedElement(
            rememberSharedContentState(key = key),
            animatedVisibilityScope = navScope
        )
    }
}

/** Hosts [content] inside a [SharedTransitionLayout] and exposes its scope. */
@androidx.compose.animation.ExperimentalSharedTransitionApi
@Composable
fun FocusMorphHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProviderCompat(LocalSharedTransitionScope provides this) {
            content()
        }
    }
}

@Composable
private fun CompositionLocalProviderCompat(
    value: androidx.compose.runtime.ProvidedValue<*>,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(value) { content() }
}

/**
 * Real playback amplitude metered from the active [android.media.MediaPlayer]
 * session via the platform Visualizer. Requires the microphone permission the
 * app already declares for speech flows; when the meter cannot attach, the
 * hero renders the mission's static waveform line instead of animating.
 */
object WaveformMeter {
    var level by androidx.compose.runtime.mutableFloatStateOf(0f)
    var active by androidx.compose.runtime.mutableStateOf(false)

    private var visualizer: Visualizer? = null

    fun attach(context: Context, sessionId: Int) {
        release()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted || sessionId <= 0) {
            active = false
            return
        }
        try {
            val range = Visualizer.getCaptureSizeRange() ?: IntArray(0)
            val viz = Visualizer(sessionId)
            viz.captureSize = if (range.size >= 2) range[1].coerceAtMost(1024) else 1024
            viz.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, samplingRate: Int) {
                        if (waveform.isEmpty()) return
                        var sum = 0.0
                        for (b in waveform) {
                            val centered = (b.toInt() - 128) / 128.0
                            sum += centered * centered
                        }
                        level = sqrt(sum / waveform.size).toFloat().coerceIn(0f, 1f)
                    }

                    override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) = Unit
                },
                Visualizer.getMaxCaptureRate() / 2,
                true,
                false
            )
            viz.enabled = true
            visualizer = viz
            active = true
        } catch (error: Exception) {
            android.util.Log.w("FocusImmersion", "Waveform meter unavailable", error)
            active = false
        }
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        active = false
        level = 0f
    }
}

/**
 * The audio-as-hero visual: a centered bar row whose bars follow the real
 * playback RMS while metering is active, and hold a fixed mission-specific
 * silhouette otherwise. Bars never animate for decoration.
 */
@Composable
fun AnchorWaveformHero(
    seed: Int,
    playing: Boolean,
    metering: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 48
) {
    val palette = LocalVibePalette.current
    val reduced = LocalReducedMotion.current
    // Guard barCount < 2 (P2-26): barCount = 1 divides by zero in the
    // envelope (sin(±Inf) -> NaN -> NaN bar height); a single bar is the
    // honest minimum.
    val safeBarCount = barCount.coerceAtLeast(2)
    val bars = remember(seed, safeBarCount) {
        List(safeBarCount) { i ->
            val envelope = 0.35f + 0.65f * kotlin.math.sin(kotlin.math.PI * i / (safeBarCount - 1f)).toFloat()
            val texture = 0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(i * 0.71f + seed * 0.13f))
            (envelope * texture).coerceIn(0.08f, 1f)
        }
    }
    val live = playing && metering && !reduced
    val liveLevel = if (live) WaveformMeter.level else 0f
    Canvas(modifier = modifier) {
        val gap = 2.dp.toPx()
        val barWidth = (size.width - gap * (safeBarCount - 1)) / safeBarCount
        bars.forEachIndexed { index, base ->
            val amplitude = if (live) {
                // Real RMS modulates the mission's own silhouette; the centre
                // bars react more, like a real waveform.
                val centreBias = 1f - kotlin.math.abs(index - safeBarCount / 2f) / safeBarCount
                (base * (0.7f + 1.3f * liveLevel * (0.4f + centreBias))).coerceIn(0.06f, 1f)
            } else if (playing && !reduced) {
                base * 0.9f
            } else {
                base * 0.7f
            }
            val barHeight = amplitude * size.height
            drawRoundRect(
                color = palette.accentFor(DsMood.PRIMARY).copy(alpha = if (playing) 0.95f else 0.5f),
                topLeft = Offset(index * (barWidth + gap), (size.height - barHeight) / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )
        }
    }
}

/**
 * Depth & glass: a blurred backdrop layer of the stage art under a warm scrim.
 * Blur renders on API 31+; earlier versions get a denser scrim, so contrast
 * under the content is guaranteed everywhere.
 */
@Composable
fun StageBackdrop(
    backdrop: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (canBlur) Modifier.blur(26.dp) else Modifier)
        ) {
            backdrop()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (canBlur) {
                        Brush.verticalGradient(
                            listOf(
                                palette.canvasBg.copy(alpha = 0.55f),
                                palette.canvasBg.copy(alpha = 0.86f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                palette.canvasBg.copy(alpha = 0.82f),
                                palette.canvasBg
                            )
                        )
                    }
                )
        )
    }
}

/**
 * Draw-on data marks: weekly evidence bars rise to their real values once,
 * then stay. Under reduced motion they render complete immediately. Values
 * are what the aggregator measured — never zero-filled.
 */
@Composable
fun DsDrawOnBars(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    highlight: Color? = null
) {
    // Labels and values drive two separate layouts (P2-14): a mismatch
    // silently misaligns every label, so fail loudly instead.
    require(labels.size == values.size) {
        "DsDrawOnBars: labels (${labels.size}) must match values (${values.size})"
    }
    // Negative values draw off-canvas; clamp them away (P2-14).
    val safeValues = values.map { it.coerceAtLeast(0f) }
    val palette = LocalVibePalette.current
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = 1f,
        // Draw-on over Motion.LAYOUT_MS (P2-1): was a hardcoded 700 ms plus a
        // 120 ms start delay, over the Motion maximum and no token.
        animationSpec = if (reduced) tween(0) else tween(Motion.LAYOUT_MS),
        label = "drawOn"
    )
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            if (safeValues.isEmpty()) return@Canvas
            val maxV = (safeValues.maxOrNull() ?: 1f).coerceAtLeast(0.001f)
            val gap = 6.dp.toPx()
            val barWidth = (size.width - gap * (safeValues.size - 1)) / safeValues.size
            // Too many values for the width: no room for a bar (P2-14).
            if (barWidth <= 0f) return@Canvas
            safeValues.forEachIndexed { index, value ->
                val h = (value / maxV) * size.height * progress
                drawRoundRect(
                    color = highlight ?: palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.85f),
                    topLeft = Offset(index * (barWidth + gap), size.height - h),
                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Per-anchor art treatment: the existing chapter painting is mapped into an
 * amber duotone (warm) or a slate duotone (cool) determined by the anchor id,
 * so every mission owns its stage without inventing new artwork.
 */
fun duotoneMatrix(anchorId: String): ColorMatrixColorFilter {
    val warm = anchorId.hashCode() and 1 == 0
    return if (warm) {
        // Luminance mapped onto a dark-canvas → amber ramp.
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.45f, 0.45f, 0.10f, 0f, 0.16f,
                    0.30f, 0.50f, 0.10f, 0f, 0.09f,
                    0.08f, 0.16f, 0.08f, 0f, 0.02f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    } else {
        // Cool slate ramp for contrast against the warm anchors.
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.32f, 0.34f, 0.30f, 0f, 0.10f,
                    0.30f, 0.36f, 0.30f, 0f, 0.12f,
                    0.30f, 0.34f, 0.36f, 0f, 0.16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}

/** Themed empty / error / offline / completion / achievement state in the
 * stage's own art direction. The mark above the title is typographic, in the
 * same voice as the rest of the stage: "· · ·" (nothing here yet), "— ⟶"
 * (no connection), "!" (something failed), "✓" (done — success green),
 * "★" (an achievement — editorial gold). No generic Material icon, no raw
 * spinner: every state is a designed stage moment with the same title, body
 * and optional ghost action. (29 Nov 2026, lane E — SUCCESS and ACHIEVEMENT
 * added: completion and achievement previously had no DsStateView kind, only
 * the one-off FocusCelebration and lane D's SuccessReward.) */
@Composable
fun DsStateView(
    kind: DsStateKind,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    // Both-or-neither (P2-8): a label without an action (or vice versa) used
    // to silently drop the button with no warning.
    require((actionLabel == null) == (onAction == null)) {
        "DsStateView: actionLabel and onAction must be set together"
    }
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DsSpace.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text(
            text = when (kind) {
                DsStateKind.EMPTY -> "· · ·"
                DsStateKind.OFFLINE -> "— ⟶"
                DsStateKind.ERROR -> "!"
                DsStateKind.SUCCESS -> "✓"
                DsStateKind.ACHIEVEMENT -> "★"
            },
            style = MaterialTheme.typography.titleLarge,
            color = palette.accentFor(
                when (kind) {
                    DsStateKind.ERROR -> DsMood.DANGER
                    DsStateKind.SUCCESS -> DsMood.SUCCESS
                    DsStateKind.ACHIEVEMENT -> DsMood.GOLD
                    else -> DsMood.NEUTRAL
                }
            ),
            textAlign = TextAlign.Center,
            // Decorative glyph (P2-8): hidden from TalkBack so it does not
            // announce punctuation ("Ausrufezeichen", "Stern").
            modifier = Modifier.clearAndSetSemantics { }
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            DsGhostAction(text = actionLabel, onClick = onAction)
        }
    }
}

/**
 * States [DsStateView] can render. EMPTY / OFFLINE / ERROR are the original
 * three; SUCCESS is a completed task or flow (green "✓"), ACHIEVEMENT is a
 * milestone worth marking (gold "★") — both added 29 Nov 2026 (lane E) so
 * completion and achievement have a designed state instead of a generic
 * default. Loading is intentionally NOT a kind here: loading renders as a
 * [DsSkeletonLine]/[DsSkeletonLines] placeholder that mirrors the layout it
 * stands in for, never as a spinner.
 */
enum class DsStateKind { EMPTY, OFFLINE, ERROR, SUCCESS, ACHIEVEMENT }

/**
 * Quiet Focus-Stage celebration: one amber particle bloom plus a serif verdict
 * line, fired once per debrief. Reduced motion keeps the verdict line only:
 * it renders statically at full opacity, with no bloom and no fade — the
 * verdict is the only part that teaches, so it must survive reduced motion
 * (29 Nov 2026, motion rework, recon-opening-motion §B2-19: the old code
 * animated to progress 1 instantly under reduced motion, which made `visible`
 * false and the celebration — verdict included — never render at all).
 * onFinished still fires in both modes.
 */
@Composable
fun FocusCelebration(
    headline: String,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val reduced = LocalReducedMotion.current
    if (reduced) {
        LaunchedEffect(Unit) { onFinished() }
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(DsSpace.lg)
            )
        }
        return
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxDistance = remember(density) { with(density) { 180.dp.toPx() } }
    val progress = remember { androidx.compose.runtime.mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        val anim = androidx.compose.animation.core.Animatable(0f)
        // Motion.DRAMATIC_MS, instant under reduced motion (P2-1): the
        // verdict used to fade out over a hardcoded 1.4 s even under
        // reduced motion. Under reduced motion the animation is instant, so
        // progress jumps to 1f, nothing renders, and onFinished still fires.
        anim.animateTo(1f, tween(reducedDuration(reduced, Motion.DRAMATIC_MS))) {
            progress.value = anim.value
        }
        progress.value = 1f
        onFinished()
    }
    val visible = progress.value > 0f && progress.value < 1f
    if (!visible) return
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (!reduced) {
            val seed = remember { (0..23).toList() }
            seed.forEach { i ->
                val angle = (i / 24f) * 2f * Math.PI.toFloat()
                val distance = (0.35f + 0.65f * ((i % 5) / 4f)) * maxDistance * progress.value
                val fade = (1f - progress.value).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = kotlin.math.cos(angle) * distance
                            translationY = kotlin.math.sin(angle) * distance
                        }
                        .size(5.dp)
                        .alpha(fade)
                        .clip(DsShape.pill)
                        .background(palette.accentFor(DsMood.PRIMARY))
                )
            }
        }
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .alpha((1f - progress.value).coerceIn(0f, 1f))
                .padding(DsSpace.lg)
        )
    }
}

/**
 * Skeleton placeholder for content that is still being assembled. Pulses only
 * when motion is allowed, so it never becomes the one animation that ignores
 * the reduced-motion setting.
 */
@Composable
fun DsSkeletonLine(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 14.dp,
    widthFraction: Float = 1f,
    // No token (28 Nov 2026): default 6.dp equals miniRadiusDp, but a Dp parameter default cannot read the palette.
    corner: androidx.compose.ui.unit.Dp = 6.dp
) {
    val palette = com.example.ui.theme.LocalVibePalette.current
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    // The transition is created unconditionally and only the animated value
    // is gated: a remember below the reduced-motion branch would shift
    // slots if the flag ever flipped at runtime (P2-5).
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.5f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )
    val alpha = if (reducedMotion) 0.4f else pulse
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction.coerceIn(0.05f, 1f))
            .height(height)
            .background(palette.elevatedSurface.copy(alpha = alpha), RoundedCornerShape(corner))
    )
}
