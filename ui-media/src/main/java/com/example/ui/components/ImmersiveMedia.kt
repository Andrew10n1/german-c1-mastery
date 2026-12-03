package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PublishedTranscriptCue
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.ui.icons.AppIcon
import kotlin.math.PI
import kotlin.math.atan2

/*
 * Lane J (3 Dec 2026 Berlin, Instinct): one immersive language for podcast, video and article.
 * Same vocabulary as the Objektiv dial, setup and Über screens: navy gradient, one big serif line,
 * a tick ring, filled discs (no outlines), white chips, a bottom sheet instead of a boxed card.
 * PaletteB tokens only, no new hex.
 */

/**
 * Signature of the podcast: the cover is a living lens. A violet glow sits behind it, the photo
 * drifts in a slow zoom while audio plays, and the tick ring around it IS the progress: lit ticks
 * are heard, the lavender dot is the playhead, drag the ring to scrub.
 */
@Composable
fun MediaLens(
    photoModel: Any?,
    progress: Float,
    playing: Boolean,
    onToggle: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubDone: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackTitle: String = ""
) {
    val b = PaletteB
    val shown = progress.coerceIn(0f, 1f)
    val drift = rememberInfiniteTransition(label = "lens_drift")
    val zoom = drift.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lens_zoom"
    )
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = { onScrubDone() }, onDragCancel = { onScrubDone() }) { change, _ ->
                    val c = Offset(size.width / 2f, size.height / 2f)
                    var a = atan2(change.position.y - c.y, change.position.x - c.x) + (PI / 2.0).toFloat()
                    if (a < 0f) a += (2.0 * PI).toFloat()
                    onScrub((a / (2.0 * PI).toFloat()).coerceIn(0f, 1f))
                    change.consume()
                }
            }
            .testTag("media_lens"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to b.AccentViolet.copy(alpha = if (playing) 0.42f else 0.26f),
                    1f to b.AccentViolet.copy(alpha = 0f),
                    center = center,
                    radius = r * 1.25f
                ),
                radius = r * 1.25f,
                center = center
            )
            val ticks = 72
            for (i in 0 until ticks) {
                val lit = i.toFloat() / ticks < shown
                val long = i % 6 == 0
                rotate(i * (360f / ticks)) {
                    drawLine(
                        color = if (lit) b.AccentVioletLight else b.AccentVioletLight.copy(alpha = 0.28f),
                        start = Offset(center.x, center.y - r + 2.dp.toPx()),
                        end = Offset(center.x, center.y - r + (if (long) 14.dp.toPx() else 8.dp.toPx())),
                        strokeWidth = if (long) 3.dp.toPx() else 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            rotate(shown * 360f) {
                drawCircle(
                    color = b.GlowLavender,
                    radius = 8.dp.toPx(),
                    center = Offset(center.x, center.y - r + 22.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize(0.76f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(b.BgMid, b.BgTop)))
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { contentDescription = if (playing) "Pause" else "Abspielen" }
                .testTag("podcast_play_pause_circle"),
            contentAlignment = Alignment.Center
        ) {
            if (photoModel != null) {
                coil.compose.AsyncImage(
                    model = photoModel,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val z = if (playing) zoom.value else 1f
                            scaleX = z
                            scaleY = z
                        }
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to b.BgBase.copy(alpha = 0.05f),
                            1f to b.BgBase.copy(alpha = 0.55f)
                        )
                    )
                )
            }
            PlayDisc(playing = playing, size = 68)
        }
    }
}

/** Filled violet disc with a drawn play or pause glyph. */
@Composable
fun PlayDisc(playing: Boolean, size: Int, modifier: Modifier = Modifier) {
    val b = PaletteB
    Box(
        modifier = modifier.size(size.dp).clip(CircleShape).background(b.PrimaryFill),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size((size * 0.36f).dp)) {
            val w = this.size.width
            val h = this.size.height
            if (playing) {
                drawRect(b.TextPrimary, topLeft = Offset(w * 0.1f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h))
                drawRect(b.TextPrimary, topLeft = Offset(w * 0.64f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h))
            } else {
                val p = Path().apply {
                    moveTo(w * 0.2f, 0f)
                    lineTo(w, h / 2f)
                    lineTo(w * 0.2f, h)
                    close()
                }
                drawPath(p, b.TextPrimary)
            }
        }
    }
}

/** Flat round control: ElevatedSurface disc with a drawn skip arc and the seconds in the middle. */
@Composable
fun SkipDisc(seconds: Int, forward: Boolean, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val b = PaletteB
    Box(
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(b.ElevatedSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = (if (forward) "Vor " else "Zurück ") + "$seconds Sekunden" }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(32.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val inset = 3.dp.toPx()
            val arc = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                b.TextPrimary,
                startAngle = if (forward) -50f else 230f,
                sweepAngle = if (forward) 280f else -280f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arc,
                style = stroke
            )
            val dir = if (forward) 1f else -1f
            val tipX = if (forward) size.width - inset - 2.dp.toPx() else inset + 2.dp.toPx()
            val head = Path().apply {
                moveTo(tipX, inset - 1.dp.toPx())
                lineTo(tipX - dir * 7.dp.toPx(), inset - 4.dp.toPx())
                lineTo(tipX - dir * 7.dp.toPx(), inset + 5.dp.toPx())
                close()
            }
            drawPath(head, b.TextPrimary)
        }
        Text(
            "$seconds",
            fontFamily = InterDaylightFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = b.TextPrimary
        )
    }
}

/** White chip, the same one the Objektiv picker uses for chosen fields. */
@Composable
fun MediaChip(text: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, active: Boolean = true) {
    val b = PaletteB
    Text(
        text,
        fontFamily = InterDaylightFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = if (active) b.InkOnLight else b.TextPrimary,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (active) b.TextPrimary else b.ElevatedSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp)
            .testTag(tag)
    )
}

/** Round disc that carries an AppIcon (sleep timer). White while armed. */
@Composable
fun IconDisc(icon: AppIcon, description: String, onClick: () -> Unit, tag: String, armed: Boolean = false, modifier: Modifier = Modifier) {
    val b = PaletteB
    Box(
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (armed) b.TextPrimary else b.ElevatedSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        ThemeIcon(icon = icon, size = 24.dp, tint = if (armed) b.InkOnLight else b.TextPrimary)
    }
}

/**
 * Signature of the video: a tick scrubber. Lit ticks are played, tall violet ticks mark where the
 * transcript cues start (jump straight to a line), drag anywhere to scrub.
 */
@Composable
fun TickScrubber(
    progress: Float,
    cueFractions: List<Float>,
    onScrub: (Float) -> Unit,
    onScrubDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val b = PaletteB
    val shown = progress.coerceIn(0f, 1f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = { onScrubDone() }, onDragCancel = { onScrubDone() }) { change, _ ->
                    onScrub((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    change.consume()
                }
            }
            .testTag("video_seek")
    ) {
        val ticks = 64
        val step = size.width / ticks
        for (i in 0 until ticks) {
            val f = i.toFloat() / ticks
            val lit = f < shown
            val cue = cueFractions.any { it >= f && it < f + 1f / ticks }
            val x = step * i + step / 2f
            val h = if (cue) 34.dp.toPx() else 14.dp.toPx()
            drawLine(
                color = if (lit) b.AccentVioletLight else b.AccentVioletLight.copy(alpha = if (cue) 0.6f else 0.25f),
                start = Offset(x, size.height / 2f - h / 2f),
                end = Offset(x, size.height / 2f + h / 2f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Transcript as a sheet that grows out of the bottom edge, not a boxed card: rounded top, a handle,
 * big serif lines, the active line bright. Compact mode shows previous, current and next only.
 */
@Composable
fun TranscriptSheet(
    cues: List<PublishedTranscriptCue>,
    activeIndex: Int,
    listState: LazyListState,
    follow: Boolean,
    onFollowChange: (Boolean) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSeek: (Int) -> Unit,
    onWordTapped: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    emptyTitle: String? = null,
    emptyReason: String = "",
    headerNote: String = ""
) {
    val b = PaletteB
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(b.CardSurface, b.BgBase)))
            .testTag("transcript_sheet")
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .clickable(role = Role.Button) { onExpandedChange(!expanded) }
                    .testTag("transcript_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(b.TextSecondary.copy(alpha = 0.45f)))
            }
            if (emptyTitle != null) {
                Text(emptyTitle, style = daylightSerif(30.sp), color = b.TextPrimary, modifier = Modifier.testTag("media_no_transcript"))
                Spacer(Modifier.size(6.dp))
                Text(
                    emptyReason,
                    fontFamily = InterDaylightFamily,
                    fontSize = 14.sp,
                    color = b.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "TRANSKRIPT",
                        style = DaylightLabel,
                        color = b.TextSecondary.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (follow) "MITFOLGEN" else "ZUR AKTUELLEN ZEILE",
                        style = DaylightLabel,
                        color = if (follow) b.AccentVioletLight else b.InkOnLight,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .then(
                                if (follow) Modifier else Modifier
                                    .padding(vertical = 6.dp)
                                    .clip(CircleShape)
                                    .background(b.TextPrimary)
                            )
                            .clickable(role = Role.Button) { onFollowChange(!follow) }
                            .padding(horizontal = if (follow) 0.dp else 16.dp, vertical = if (follow) 14.dp else 12.dp)
                            .testTag(if (follow) "podcast_autofollow" else "podcast_jump_current")
                    )
                }
                if (headerNote.isNotBlank()) {
                    Text(
                        headerNote,
                        fontFamily = InterDaylightFamily,
                        fontSize = 12.sp,
                        color = b.TextSecondary.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.size(6.dp))
                }
                if (expanded) {
                    LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        itemsIndexed(cues) { index, cue ->
                            val active = index == activeIndex
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("podcast_cue_$index"),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val ms = cue.startMs
                                if (ms != null) {
                                    Text(
                                        formatPlaybackTimeMs(ms.toInt()),
                                        style = DaylightLabel,
                                        color = if (active) b.AccentVioletLight else b.TextSecondary.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .width(44.dp)
                                            .heightIn(min = 28.dp)
                                            .clickable(role = Role.Button) { onSeek(ms.toInt()) }
                                            .padding(top = 6.dp)
                                            .testTag("podcast_cue_seek_$index")
                                    )
                                }
                                TappableGermanText(
                                    text = cue.text,
                                    onWordTapped = onWordTapped,
                                    modifier = Modifier.weight(1f),
                                    style = daylightSerif(if (active) 24.sp else 20.sp),
                                    color = if (active) b.TextPrimary else b.TextSecondary.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth().testTag("podcast_current_phrase")) {
                        cues.getOrNull(activeIndex - 1)?.let {
                            Text(it.text, style = daylightSerif(18.sp), color = b.TextSecondary.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        cues.getOrNull(activeIndex)?.let {
                            TappableGermanText(
                                text = it.text,
                                onWordTapped = onWordTapped,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                style = daylightSerif(26.sp),
                                color = b.TextPrimary
                            )
                        }
                        cues.getOrNull(activeIndex + 1)?.let {
                            Text(it.text, style = daylightSerif(18.sp), color = b.TextSecondary.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/** Small round "i" disc: opens the Quelle & Bild sheet. Quiet by design. */
@Composable
fun SourceInfoButton(onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val b = PaletteB
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Quelle und Bild" }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(b.ElevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            Text("i", style = daylightSerif(17.sp, italic = true), color = b.TextPrimary)
        }
    }
}

/**
 * One bottom sheet for everything that is not the content: image credit and licence, extraction
 * note, source, original link. Lives behind [SourceInfoButton] so the reading view stays clean.
 * Lane J, 3 Dec 2026 Berlin (Instinct).
 */
@Composable
fun SourceSheet(
    lines: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionTag: String = "source_sheet_action",
    onAction: () -> Unit = {}
) {
    val b = PaletteB
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(b.BgBase.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss)
            .testTag("source_sheet_scrim"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(b.CardSurface, b.BgBase)))
                .clickable(enabled = false, onClick = {})
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("source_sheet")
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(b.TextSecondary.copy(alpha = 0.45f)))
            }
            Text("Quelle & Bild", style = daylightSerif(32.sp), color = b.TextPrimary)
            Spacer(Modifier.size(14.dp))
            lines.filter { it.second.isNotBlank() }.forEach { (label, value) ->
                Text(label.uppercase(), style = DaylightLabel, color = b.AccentVioletLight)
                Spacer(Modifier.size(4.dp))
                Text(
                    value,
                    fontFamily = InterDaylightFamily,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = b.TextPrimary.copy(alpha = 0.88f)
                )
                Spacer(Modifier.size(16.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (actionLabel != null) {
                    Text(
                        actionLabel,
                        style = DaylightLabel,
                        color = b.InkOnLight,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(b.TextPrimary)
                            .clickable(role = Role.Button, onClick = onAction)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag(actionTag)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Schließen",
                    style = DaylightLabel,
                    color = b.AccentVioletLight,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(vertical = 16.dp)
                        .testTag("source_sheet_close")
                )
            }
        }
    }
}
