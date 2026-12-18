package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareGlow
import androidx.compose.ui.text.style.Hyphens
import kotlin.math.roundToInt

/**
 * "Dein Deutsch" (3 Dec 2026, Instinct, lane I; UNCOMPILED until CI): the personalisation flow as
 * ONE continuous piece. Four stages share one progress line and one photo room that never cuts:
 * Opening (full-bleed poster, slow parallax), Dial ([ObjektivPicker]), Mix (chosen cities merge,
 * weights are light only: no sliders, no numbers), Reveal (the first day built from the picks).
 * Data in/out is plain: [options]/[selected]/[weights] come from Lane M's Fachgebiet state
 * (contentFields, contentFieldWeights 0-100, missing = 50); [onToggle]/[onWeight] call
 * toggleContentField / setContentFieldWeight. Photos: licensed DaylightPlaces only, PaletteB only.
 */
data class DayLine(val time: String, val text: String, val kind: String)

private const val STAGE_COUNT = 4

/** "Ich arbeite in X, lese gern über Y und möchte Z klingen." Parts that are empty drop out. */
fun personalSentence(fields: List<String>, interests: List<String>, style: String?): String? {
    fun join(l: List<String>) = when (l.size) {
        0 -> ""
        1 -> l[0]
        else -> l.dropLast(1).joinToString(", ") + " und " + l.last()
    }
    val parts = buildList {
        if (fields.isNotEmpty()) add("arbeite in ${join(fields)}")
        if (interests.isNotEmpty()) add("lese gern über ${join(interests)}")
        if (!style.isNullOrBlank()) add("möchte $style klingen")
    }
    if (parts.isEmpty()) return null
    return "Ich " + parts.joinToString(", ").let { p ->
        val i = p.lastIndexOf(", ")
        if (i > 0) p.substring(0, i) + " und" + p.substring(i + 1) else p
    } + "."
}

@Composable
fun PersonalisationFlow(
    options: List<LensOption>,
    selected: Set<String>,
    weights: Map<String, Int>,
    onToggle: (String) -> Unit,
    onWeight: (String, Int) -> Unit,
    dayLines: List<DayLine>,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    openingPhoto: Int = LensPhotoPool.first(),
    openingPlace: String = "",
    payoff: ((LensOption) -> String)? = null,
    soundEnabled: Boolean = false,
    /** One-sentence result for the reveal, see [personalSentence]; null hides it. */
    sentence: String? = null,
    /** Quiet "Später" top right during opening, dial and mix; null hides it. */
    onSkip: (() -> Unit)? = null
) {
    val b = PaletteB
    var stage by rememberSaveable { mutableIntStateOf(0) }
    val chosen = options.filter { it.id in selected }
    val roomPhoto = chosen.firstOrNull()?.photo ?: openingPhoto

    val animateWorld = com.example.ui.ds.LocalSonareReveal.current && !renderAnimationsStatic
    val lensDepth = androidx.compose.animation.core.animateFloatAsState(
        (stage / (STAGE_COUNT - 1f)).coerceIn(0f, 1f),
        animationSpec = tween(if (animateWorld) 420 else 0, easing = com.example.ui.ds.SonareMotion.EaseEnter),
        label = "first_run_camera_chapter"
    )
    Box(modifier.fillMaxSize().background(b.BgBase).testTag("flow_root")) {
        androidx.compose.runtime.CompositionLocalProvider(LocalFirstRunArtworkDepth provides lensDepth) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    if (animateWorld) com.example.ui.ds.sonareStepFade()
                    else androidx.compose.animation.ContentTransform(androidx.compose.animation.EnterTransition.None, androidx.compose.animation.ExitTransition.None)
                },
                label = "flow_stage"
            ) { s ->
                when (s) {
                    0 -> FlowOpening(openingPhoto, openingPlace) { stage = 1 }
                    1 -> ObjektivPicker(
                        kicker = "Dein Feld",
                        headline = "Drehe, bis es passt.",
                        options = options,
                        selected = selected,
                        onToggle = onToggle,
                        doneLabel = "Weiter",
                        onDone = { if (selected.isNotEmpty()) stage = 2 },
                        payoff = payoff,
                        soundEnabled = soundEnabled
                    )
                    2 -> MixLight(chosen, weights, onWeight, onNext = { stage = 3 })
                    else -> FlowReveal(roomPhoto, chosen.map { it.label }, dayLines, sentence, onFinish)
                }
            }
        }
        if (onSkip != null && stage < 3) {
            com.example.ui.ds.AppButton(
                text = "Später",
                onClick = onSkip,
                style = com.example.ui.ds.AppButtonStyle.Tertiary,
                fullWidth = false,
                tag = "flow_skip",
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 8.dp)
            )
        }
        // One progress line across all stages.
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)
                .semantics { contentDescription = "Schritt ${stage + 1} von $STAGE_COUNT" }.testTag("flow_progress"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(STAGE_COUNT) { i ->
                // Worker 3 (4 Dec 2026, UNCOMPILED): 5dp segments, the fill animates in, current stage is brightest.
                val fill = com.example.ui.ds.rememberSonareFill(if (i <= stage) 1f else 0f, durationMs = 500)
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(b.TextPrimary.copy(alpha = 0.22f))
                ) {
                    Box(
                        Modifier.fillMaxWidth(fill).fillMaxHeight()
                            .background(if (i == stage) b.TextPrimary else b.AccentVioletLight)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowOpening(photo: Int, place: String, onStart: () -> Unit) {
    val compact = LocalConfiguration.current.screenWidthDp < 365 || LocalDensity.current.fontScale > 1.25f
    val headlineSize = if (compact) 54.sp else 88.sp
    val b = PaletteB
    // Static under Robolectric (10 Dec 2026): an infinite transition never lets Compose idle in tests.
    val drift = if (renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current || LocalEditorialCityFrame.current != null) 0f else {
        val t = rememberInfiniteTransition(label = "opening_parallax")
        t.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "drift"
        ).value
    }
    Box(Modifier.fillMaxSize().testTag("flow_opening")) {
        DaylightPhoto(
            imageRes = photo,
            focusY = 0.45f,
            wash = listOf(0f to b.BgMid, 1f to b.BgTop),
            scrim = listOf(
                0f to b.BgBase.copy(alpha = 0.35f),
                0.4f to b.BgBase.copy(alpha = 0.0f),
                0.65f to b.BgBase.copy(alpha = 0.55f),
                1f to b.BgBase
            ),
            brightness = 1.1f,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1.16f + 0.06f * drift
                    scaleX = s; scaleY = s
                    translationX = (drift - 0.5f) * 36f
                }
        )
        FirstRunArtworkWindow(height = 223.dp, grade = .32f)
        Box(Modifier.fillMaxSize().sonareGlow(color = b.AccentViolet, alpha = 0.30f, centerX = 0.2f, centerY = 0.78f, radiusFraction = 0.7f))
        DaylightGrain(Modifier.fillMaxSize())
        if (place.isNotBlank()) {
            Text(
                place.uppercase(), style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 56.dp)
            )
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()
            .let { if (compact) it.padding(top = 76.dp).verticalScroll(rememberScrollState()) else it }
            .padding(start = 24.dp, end = 24.dp, bottom = 44.dp)) {
            Text("Dein", style = daylightSerif(headlineSize, lineHeightEm = 0.9f), color = b.TextPrimary)
            Text("Deutsch.", style = daylightSerif(headlineSize, italic = true, lineHeightEm = 0.9f), color = b.AccentVioletLight)
            Spacer(Modifier.size(14.dp))
            Text(
                "Vier Szenen. Eine Minute. Danach beginnt dein Tag.",
                fontFamily = InterDaylightFamily, fontSize = 15.sp,
                color = b.TextSecondary.copy(alpha = 0.85f), modifier = Modifier.widthIn(max = 280.dp)
            )
            Spacer(Modifier.size(28.dp))
            com.example.ui.ds.AppButton(
                text = "Beginnen",
                onClick = onStart,
                trailingIcon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowForward,
                fullWidth = false,
                tag = "flow_start"
            )
        }
    }
}

/** Weight word for the caption; the UI never shows a number. */
internal fun weightWord(percent: Int): String = when {
    percent >= 67 -> "stark"
    percent >= 34 -> "mittel"
    else -> "leise"
}

/**
 * Mix step (UX idea 3): each chosen field is a light node over its city photo. Drag a node up
 * to brighten that city in the shared picture, down to dim it. Photos are masked, graded layers
 * (radial alpha mask, no screen blend) with a slow light sweep across the whole picture.
 */
@Composable
private fun MixLight(
    chosen: List<LensOption>,
    weights: Map<String, Int>,
    onWeight: (String, Int) -> Unit,
    onNext: () -> Unit
) {
    // 5 Dec 2026 (worker 3, audit D1; UNCOMPILED): the floating light orbs are gone. Each chosen field is one
    // editorial row: serif name, the weight word, and a three-step control (Leise, Mittel, Stark).
    val b = PaletteB
    val steps = listOf("Leise" to 25, "Mittel" to 55, "Stark" to 85)
    Box(Modifier.fillMaxSize().background(b.BgBase).testTag("flow_mix")) {
        FirstRunArtworkWindow(height = 164.dp, grade = .77f)
        Column(
            Modifier.align(Alignment.TopStart).fillMaxWidth()
                .padding(top = 72.dp, bottom = 112.dp).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("THEMEN GEWICHTEN", style = DaylightLabel, color = b.TextSecondary)
                Text("Wie viel davon in deinem Tag?", style = daylightSerif(34.sp).copy(hyphens = Hyphens.Auto), color = b.TextPrimary)
            }
            chosen.forEach { o ->
                val w = (weights[o.id] ?: 50).coerceIn(0, 100)
                val current = steps.minByOrNull { kotlin.math.abs(it.second - w) }?.first
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .semantics {
                            contentDescription = "${o.label}, ${weightWord(w)}"
                            stateDescription = weightWord(w)
                        }
                        .testTag("mix_node_${o.id}"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(o.label, style = daylightSerif(24.sp), color = b.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        steps.forEach { (name, value) ->
                            val on = name == current
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (on) b.AccentVioletLight else Color.White.copy(alpha = 0.08f))
                                    .clickable(role = Role.RadioButton) { onWeight(o.id, value) }
                                    .testTag("mix_${o.id}_$name"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    name,
                                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (on) b.BgBase else b.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "STARK = HÄUFIGER IN DEINEM TAG", style = DaylightLabel,
                color = b.TextSecondary, modifier = Modifier.weight(1f).padding(end = 16.dp)
            )
            FlowButton("Weiter", onNext, "mix_next", Modifier.width(150.dp))
        }
    }
}

/** Reveal: the title settles, then the first day's lines draw in, staggered (UX idea 2). */
@Composable
private fun FlowReveal(photo: Int, fields: List<String>, lines: List<DayLine>, sentence: String?, onFinish: () -> Unit) {
    val b = PaletteB
    val compact = LocalConfiguration.current.screenWidthDp < 365 || LocalDensity.current.fontScale > 1.25f
    val headlineSize = if (compact) 52.sp else 78.sp
    val shouldMove = com.example.ui.ds.LocalSonareReveal.current && !renderAnimationsStatic
    val title = remember { Animatable(if (shouldMove) 0f else 1f) }
    val rows = remember(lines) { lines.map { Animatable(if (shouldMove) 0f else 1f) } }
    LaunchedEffect(lines, shouldMove) {
        if (shouldMove) {
            title.animateTo(1f, tween(900))
            rows.forEach { a -> a.animateTo(1f, tween(500)) }
        } else {
            title.snapTo(1f)
            rows.forEach { it.snapTo(1f) }
        }
    }
    Box(Modifier.fillMaxSize().testTag("flow_reveal")) {
        DaylightPhoto(
            imageRes = photo,
            focusY = 0.4f,
            wash = listOf(0f to b.BgMid, 1f to b.BgTop),
            scrim = listOf(
                0f to b.BgBase.copy(alpha = 0.3f),
                0.25f to b.BgBase.copy(alpha = 0.1f),
                0.55f to b.BgBase.copy(alpha = 0.88f),
                1f to b.BgBase
            ),
            modifier = Modifier.fillMaxSize()
        )
        FirstRunArtworkWindow(height = 175.dp, grade = .65f)
        DaylightGrain(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(top = 72.dp)
            .let { if (compact) it.verticalScroll(rememberScrollState()) else it }
            .padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text(
                ("Dein erster Tag" + if (fields.isNotEmpty()) " · " + fields.joinToString(", ") else "").uppercase(),
                style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.8f), maxLines = 2
            )
            Spacer(Modifier.size(24.dp))
            Column(Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 30f }) {
                Text("Dein", style = daylightSerif(headlineSize, lineHeightEm = 0.92f), color = b.TextPrimary)
                Text("Deutsch.", style = daylightSerif(headlineSize, italic = true, lineHeightEm = 0.92f), color = b.AccentVioletLight)
            }
            if (!sentence.isNullOrBlank()) {
                Spacer(Modifier.size(18.dp))
                Text(
                    sentence,
                    style = daylightSerif(26.sp, italic = true),
                    color = b.TextPrimary,
                    modifier = Modifier
                        .graphicsLayer { alpha = title.value }
                        .testTag("flow_sentence")
                )
            }
            if (compact) Spacer(Modifier.height(22.dp)) else Spacer(Modifier.weight(1f))
            lines.forEachIndexed { i, l ->
                val a = rows.getOrNull(i)?.value ?: 1f
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = a; translationY = (1f - a) * 16f }
                        .padding(top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(l.time, style = DaylightLabel, color = b.AccentVioletLight, modifier = Modifier.width(56.dp).padding(top = 8.dp))
                    Text(l.text, style = daylightSerif(24.sp).copy(hyphens = Hyphens.Auto), color = b.TextPrimary, modifier = Modifier.weight(1f))
                    Text(l.kind.uppercase(), style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.padding(start = 8.dp, top = 8.dp))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(b.TextPrimary.copy(alpha = 0.16f * a)))
            }
            Spacer(Modifier.size(20.dp))
            FlowButton("Tag beginnen", onFinish, "flow_finish", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FlowButton(text: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    com.example.ui.ds.AppButton(text = text, onClick = onClick, tag = tag, modifier = modifier)
}

/**
 * "Mein Mix" chip for Heute (UX idea 5): a quiet pill that opens the flow's dial. Placement in
 * the Heute header belongs to Lane J's file; this is the piece to drop in.
 */
@Composable
fun MeinMixChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val b0 = PaletteB
    // Spec s4: one primary per screen; "Mein Mix" is a quiet tertiary text action, no box.
    // 6 Dec 2026 (worker 3, rc-2 critique): pulled left by the tertiary button's internal 12dp
    // padding, so the label lands on the screen's shared left margin like plain text.
    // 6 Dec 2026 (worker 3, rc-3 critique): the tertiary action's own 48dp touch height pushed
    // it far from the cover CTA; pulled up so the gap reads as one rhythm.
    Box(modifier.fillMaxWidth().offset(x = (-12).dp, y = (-8).dp), contentAlignment = Alignment.CenterStart) {
        com.example.ui.ds.AppButton(
            text = label,
            onClick = onClick,
            style = com.example.ui.ds.AppButtonStyle.Tertiary,
            fullWidth = false,
            tag = "mein_mix_chip",
            modifier = Modifier.heightIn(min = 48.dp)
        )
    }
}

/**
 * "Heute anders" (UX idea 5): a one-day override. Pure UI; the caller keeps the override in
 * session state only and never writes the profile.
 */
@Composable
fun HeuteAndersSwitch(on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val b = PaletteB
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .semantics { stateDescription = if (on) "An" else "Aus" }
            .testTag("heute_anders"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(width = 40.dp, height = 24.dp).clip(CircleShape)
                .background(if (on) b.PrimaryFill else b.TextPrimary.copy(alpha = 0.2f))
        ) {
            Box(
                Modifier.padding(3.dp).size(18.dp).offset(x = if (on) 16.dp else 0.dp)
                    .clip(CircleShape).background(b.TextPrimary)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text("HEUTE ANDERS", style = DaylightLabel, color = b.TextSecondary)
    }
}
