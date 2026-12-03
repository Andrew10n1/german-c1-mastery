package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * First-run setup (3 Dec 2026, Instinct, lane I; UNCOMPILED until CI), steps after the Dein Deutsch
 * mix: 0 Ziel (exam month or "einfach besser"), 1 Zeit (10/20/40 and a reminder hour), 2 Startpunkt
 * (optional placement), 3 Ton & Schrift (dial tick, app text size). Every step is one tap or one
 * gesture, has defaults pre-filled and a quiet "Später". The photo room is the user's field city
 * ([roomPhoto]) and the field words ([fieldWord]) appear in the headlines. Progress is light: a
 * glowing line with one node per step. Reduce-motion (animator scale 0) swaps parallax and the
 * light sweep for a plain crossfade. All state is hoisted; storage is the caller's: exam date =
 * examEpochDay, text size = appTextScale, tick = dialTickSound (Lane M), goal minutes and
 * reminder = the existing Profil settings. PaletteB only, no gold, no outline ghost buttons.
 */
@Composable
fun FirstRunSetup(
    roomPhoto: Int,
    fieldWord: String?,
    examEpochDay: Long?,
    onExamEpochDay: (Long?) -> Unit,
    goalMinutes: Int,
    onGoalMinutes: (Int) -> Unit,
    remindersEnabled: Boolean,
    reminderHour: Int,
    onReminder: (enabled: Boolean, hour: Int) -> Unit,
    textScale: Float,
    onTextScale: (Float) -> Unit,
    tickSound: Boolean,
    onTickSound: (Boolean) -> Unit,
    onOpenPlacement: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    /** False when a parent flow already draws the progress line. */
    showProgress: Boolean = true
) {
    val b = PaletteB
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    var step by rememberSaveable { mutableIntStateOf(0) }
    val last = 3

    fun next() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (step >= last) onFinish() else step += 1
    }

    val drift = if (reduceMotion) null else rememberInfiniteTransition(label = "setup_drift")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Reverse), label = "d")
    // One light sweep per step change.
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(step) {
        if (!reduceMotion) { sweep.snapTo(0f); sweep.animateTo(1f, tween(900)) }
    }

    Box(modifier.fillMaxSize().background(b.BgBase).testTag("setup_root")) {
        // The photo room: the user's city, blurred and slowly drifting; never cut between steps.
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val d = drift?.value ?: 0.5f
                val s = 1.3f + 0.05f * d
                scaleX = s; scaleY = s; translationX = (d - 0.5f) * 30f
            }
        ) {
            DaylightPhoto(
                imageRes = roomPhoto,
                focusY = 0.5f,
                wash = listOf(0f to b.BgMid, 1f to b.BgTop),
                scrim = listOf(0f to b.BgBase.copy(alpha = 0.45f), 0.45f to b.BgBase.copy(alpha = 0.7f), 1f to b.BgBase),
                brightness = 1.0f,
                modifier = Modifier.fillMaxSize()
            )
        }
        DaylightGrain(Modifier.fillMaxSize())

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduceMotion) fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                else (fadeIn(tween(600, delayMillis = 150)) + slideInHorizontally(tween(700)) { it / 8 }) togetherWith
                    (fadeOut(tween(350)) + slideOutHorizontally(tween(500)) { -it / 8 })
            },
            label = "setup_step"
        ) { s ->
            when (s) {
                0 -> StepZiel(fieldWord, examEpochDay, onExamEpochDay, today, haptic::performHapticFeedback, ::next)
                1 -> StepZeit(goalMinutes, onGoalMinutes, remindersEnabled, reminderHour, onReminder, haptic::performHapticFeedback, ::next)
                2 -> StepStart(fieldWord, onOpenPlacement = { onOpenPlacement(); next() }, onLater = ::next)
                else -> StepTonSchrift(textScale, onTextScale, tickSound, onTickSound, ::next)
            }
        }

        // Light sweep across the screen on each step change.
        if (!reduceMotion) {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val p = sweep.value
                    if (p < 1f) {
                        drawRect(
                            Brush.linearGradient(
                                0.0f to Color.Transparent,
                                0.5f to b.TextPrimary.copy(alpha = 0.22f * (1f - p)),
                                1.0f to Color.Transparent,
                                start = Offset(size.width * (p * 1.6f - 0.6f), 0f),
                                end = Offset(size.width * (p * 1.6f - 0.2f), size.height)
                            )
                        )
                    }
                }
            )
        }
        if (showProgress) SetupLight(step = step + 1, count = last + 2, modifier = Modifier.align(Alignment.TopCenter))
    }
}

/** True when the system animator scale is 0 (the developer/accessibility "remove animations"). */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        runCatching {
            android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/** Progress as light: one line, one lit node per finished step. */
@Composable
private fun SetupLight(step: Int, count: Int, modifier: Modifier = Modifier) {
    val b = PaletteB
    val frac = (step.toFloat() / (count - 1)).coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .heightIn(min = 12.dp)
            .drawBehind {
                val y = size.height / 2f
                drawLine(b.TextPrimary.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                drawLine(
                    Brush.horizontalGradient(listOf(b.AccentVioletLight, b.TextPrimary)),
                    Offset(0f, y), Offset(size.width * frac, y), strokeWidth = 2.dp.toPx()
                )
                for (i in 0 until count) {
                    val x = size.width * i / (count - 1)
                    val lit = i <= step
                    if (lit) drawCircle(b.GlowLavender.copy(alpha = 0.5f), 9.dp.toPx(), Offset(x, y))
                    drawCircle(if (lit) b.TextPrimary else b.TextPrimary.copy(alpha = 0.35f), 4.dp.toPx(), Offset(x, y))
                }
            }
    )
}

@Composable
private fun StepHead(kicker: String, line1: String, line2: String) {
    val b = PaletteB
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(800, delayMillis = 200)) }
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 72.dp).graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 24f }) {
        Text(kicker.uppercase(), style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.75f))
        Spacer(Modifier.size(12.dp))
        Text(line1, style = daylightSerif(44.sp), color = b.TextPrimary)
        Text(line2, style = daylightSerif(44.sp, italic = true), color = b.AccentVioletLight)
    }
}

@Composable
private fun SetupFooter(primary: String, onPrimary: () -> Unit, onLater: (() -> Unit)?, tag: String, modifier: Modifier = Modifier) {
    val b = PaletteB
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (onLater != null) {
            Text(
                "SPÄTER", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.75f), textAlign = TextAlign.Center,
                modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onLater).padding(vertical = 14.dp, horizontal = 24.dp).testTag("${tag}_later")
            )
        }
        Box(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(b.PrimaryFill)
                .clickable(role = Role.Button, onClick = onPrimary).testTag(tag),
            contentAlignment = Alignment.Center
        ) {
            Text(primary, fontFamily = InterDaylightFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = b.TextPrimary, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun SetupPill(text: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    val b = PaletteB
    Text(
        text, fontFamily = InterDaylightFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        color = if (selected) b.InkOnLight else b.TextPrimary,
        modifier = Modifier.heightIn(min = 48.dp).clip(CircleShape)
            .background(if (selected) b.TextPrimary else b.ElevatedSurface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { stateDescription = if (selected) "Gewählt" else "" }
            .padding(horizontal = 18.dp, vertical = 14.dp).testTag(tag)
    )
}

private fun monthStart(today: LocalDate, plus: Int): LocalDate = today.withDayOfMonth(1).plusMonths(plus.toLong() + 1)

@Composable
private fun StepZiel(
    fieldWord: String?, exam: Long?, onExam: (Long?) -> Unit, today: LocalDate,
    haptic: (HapticFeedbackType) -> Unit, onNext: () -> Unit
) {
    val b = PaletteB
    Box(Modifier.fillMaxSize().testTag("setup_ziel")) {
        StepHead("Ziel", "Wann willst du", "ankommen?")
        val months = (0 until 7).map { monthStart(today, it) }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            months.forEach { m ->
                val end = m.plusMonths(1).minusDays(1).toEpochDay()
                val on = exam == end
                Text(
                    m.month.getDisplayName(TextStyle.FULL, Locale.GERMAN) + if (m.monthValue == 1 || m.year != today.year) " ${m.year}" else "",
                    style = daylightSerif(if (on) 56.sp else 32.sp),
                    color = if (on) b.TextPrimary else b.TextPrimary.copy(alpha = 0.72f),
                    modifier = Modifier.heightIn(min = 48.dp)
                        .clickable(role = Role.RadioButton) { haptic(HapticFeedbackType.TextHandleMove); onExam(end) }
                        .drawBehind {
                            if (on) drawLine(b.AccentVioletLight, Offset(-14.dp.toPx(), 0f), Offset(-14.dp.toPx(), size.height), strokeWidth = 3.dp.toPx())
                        }
                        .testTag("setup_month_${m.monthValue}_${m.year}")
                )
            }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            Row(Modifier.padding(horizontal = 24.dp)) {
                SetupPill("Ich will einfach besser werden", exam == null, { onExam(null) }, "setup_no_exam")
            }
            SetupFooter("Weiter", onNext, onNext, "setup_ziel_next")
        }
    }
}

@Composable
private fun StepZeit(
    goal: Int, onGoal: (Int) -> Unit, remindersEnabled: Boolean, hour: Int, onReminder: (Boolean, Int) -> Unit,
    haptic: (HapticFeedbackType) -> Unit, onNext: () -> Unit
) {
    val b = PaletteB
    Box(Modifier.fillMaxSize().testTag("setup_zeit")) {
        StepHead("Zeit", "Wie viel Zeit", "pro Tag?")
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(10, 20, 40).forEach { m ->
                    val on = goal == m
                    val d = if (on) 124.dp else 96.dp
                    Box(
                        Modifier.size(d).drawBehind {
                            if (on) drawCircle(Brush.radialGradient(listOf(b.GlowLavender.copy(alpha = 0.5f), Color.Transparent), radius = size.minDimension * 0.9f))
                        }.clip(CircleShape)
                            .background(if (on) b.PrimaryFill.copy(alpha = 0.35f) else b.TextPrimary.copy(alpha = 0.06f))
                            .clickable(role = Role.RadioButton) { haptic(HapticFeedbackType.TextHandleMove); onGoal(m) }
                            .testTag("setup_goal_$m"),
                        contentAlignment = Alignment.Center
                    ) { Text("$m", style = daylightSerif(if (on) 56.sp else 40.sp), color = if (on) b.TextPrimary else b.TextPrimary.copy(alpha = 0.6f)) }
                }
            }
            Spacer(Modifier.size(10.dp))
            Text("MINUTEN", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.75f))
            Spacer(Modifier.size(36.dp))
            Text("ERINNERUNG", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.75f))
            Spacer(Modifier.size(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(8, 12, 19).forEach { h ->
                    SetupPill("$h Uhr", remindersEnabled && hour == h, { onReminder(true, h) }, "setup_hour_$h")
                }
                SetupPill("Aus", !remindersEnabled, { onReminder(false, hour) }, "setup_hour_off")
            }
        }
        SetupFooter("Weiter", onNext, onNext, "setup_zeit_next", Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun StepStart(fieldWord: String?, onOpenPlacement: () -> Unit, onLater: () -> Unit) {
    val b = PaletteB
    Box(Modifier.fillMaxSize().testTag("setup_start")) {
        Column(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, end = 24.dp, bottom = 170.dp)) {
            Text("STARTPUNKT", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.75f))
            Spacer(Modifier.size(12.dp))
            Text("Wo stehst du?", style = daylightSerif(58.sp, lineHeightEm = 0.95f), color = b.TextPrimary)
            Text(if (fieldWord.isNullOrBlank()) "Kurz testen." else "Kurz testen, $fieldWord.", style = daylightSerif(58.sp, italic = true, lineHeightEm = 0.95f), color = b.AccentVioletLight)
            Spacer(Modifier.size(14.dp))
            Text("Wir hören, wo du stehst. Du kannst das auch später machen.", fontFamily = InterDaylightFamily, fontSize = 15.sp, color = b.TextSecondary.copy(alpha = 0.85f), modifier = Modifier.width(290.dp))
        }
        SetupFooter("Jetzt kurz testen", onOpenPlacement, onLater, "setup_start_test", Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun StepTonSchrift(
    scale: Float, onScale: (Float) -> Unit, tick: Boolean, onTick: (Boolean) -> Unit, onFinish: () -> Unit
) {
    val b = PaletteB
    Box(Modifier.fillMaxSize().testTag("setup_ton")) {
        StepHead("Ton & Schrift", "So fühlt es sich", "gut an.")
        Column(Modifier.align(Alignment.Center).padding(horizontal = 24.dp)) {
            Text(
                "Heute lernst du, wie ein Satz klingt, bevor er stimmt.",
                style = daylightSerif((26 * scale).sp), color = b.TextPrimary,
                modifier = Modifier.testTag("setup_text_sample")
            )
            Slider(
                value = scale, onValueChange = onScale, valueRange = 0.85f..1.4f,
                colors = SliderDefaults.colors(
                    thumbColor = b.TextPrimary, activeTrackColor = b.AccentVioletLight,
                    inactiveTrackColor = b.AccentVioletLight.copy(alpha = 0.35f),
                    activeTickColor = b.AccentVioletLight, inactiveTickColor = b.AccentVioletLight.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(top = 18.dp).testTag("setup_text_scale")
            )
            Spacer(Modifier.size(24.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .clickable(role = Role.Switch) { onTick(!tick) }
                    .semantics { stateDescription = if (tick) "An" else "Aus" }
                    .testTag("setup_tick"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Sanfter Klick", style = daylightSerif(28.sp), color = b.TextPrimary)
                    Text("BEIM DREHEN DES OBJEKTIVS", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.65f))
                }
                Box(Modifier.size(width = 56.dp, height = 32.dp).clip(CircleShape).background(if (tick) b.PrimaryFill else b.TextPrimary.copy(alpha = 0.2f))) {
                    Box(Modifier.padding(4.dp).size(24.dp).graphicsLayer { translationX = if (tick) 24.dp.toPx() else 0f }.clip(CircleShape).background(b.TextPrimary))
                }
            }
        }
        SetupFooter("Fertig", onFinish, onFinish, "setup_done", Modifier.align(Alignment.BottomCenter))
    }
}
