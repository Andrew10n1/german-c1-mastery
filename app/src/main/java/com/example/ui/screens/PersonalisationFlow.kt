package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.PaletteB
import com.example.ui.ds.SonareMotion
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.renderAnimationsStatic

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

/** The aperture changes chapter; the real navigation and choices are never part of that motion. */
@Suppress("UNUSED_PARAMETER") // Keep the public opening-photo input source-compatible with older callers.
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
    sentence: String? = null,
    onSkip: (() -> Unit)? = null
) {
    val b = PaletteB
    var stage by rememberSaveable { mutableIntStateOf(0) }
    val chosen = options.filter { it.id in selected }
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    val lensDepth = animateFloatAsState(stage / (STAGE_COUNT - 1f),
        animationSpec = tween(if (live) 420 else 0, easing = SonareMotion.EaseEnter),
        label = "first_run_camera_chapter")
    val goBack: () -> Unit = { if (stage > 0) stage-- else onSkip?.invoke() }
    BackHandler(enabled = stage > 0 || onSkip != null, onBack = goBack)

    Box(modifier.fillMaxSize().background(b.BgBase).testTag("flow_root")) {
        CompositionLocalProvider(LocalFirstRunArtworkDepth provides lensDepth) {
            FirstRunArtworkWindow(height = 204.dp, grade = .72f)
            Box(Modifier.matchParentSize().sonareAperture(depth = { lensDepth.value }, strength = .65f))
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Column(Modifier.fillMaxWidth().background(b.BgBase.copy(alpha = .93f)).padding(horizontal = 20.dp)) {
                    if (onSkip != null || stage > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            if (stage > 0) AppButton("Zurück", goBack, style = AppButtonStyle.Tertiary,
                                fullWidth = false, tag = "flow_back") else Spacer(Modifier.size(1.dp))
                            if (onSkip != null) AppButton("Später", onSkip, style = AppButtonStyle.Tertiary,
                                fullWidth = false, tag = "flow_skip")
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
                        .semantics { contentDescription = "Schritt ${stage + 1} von $STAGE_COUNT" }.testTag("flow_progress"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(STAGE_COUNT) { i ->
                            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp))
                                .background(if (i <= stage) b.AccentVioletLight else b.TextPrimary.copy(alpha = .21f)))
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    key(stage) {
                        when (stage) {
                            0 -> FlowOpening(openingPlace) { stage = if (options.isEmpty()) 3 else 1 }
                            1 -> ObjektivPicker(
                                kicker = "Deine Themen", headline = "Was interessiert dich?",
                                options = options, selected = selected, onToggle = onToggle, doneLabel = "Weiter",
                                onDone = { stage = if (selected.isEmpty()) 3 else 2 },
                                payoff = payoff, soundEnabled = soundEnabled, inPersonalisation = true
                            )
                            2 -> MixLight(chosen, weights, onWeight, onNext = { stage = 3 })
                            else -> FlowReveal(chosen.map { it.label }, dayLines, sentence, onFinish)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowOpening(place: String, onStart: () -> Unit) {
    val b = PaletteB
    Column(Modifier.fillMaxSize().testTag("flow_opening")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 68.dp, end = 24.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (place.isNotBlank()) place.uppercase() else "PERSONALISIERUNG · OPTIONAL", style = DaylightLabel,
                color = b.AccentVioletLight)
            Text("Dein Deutsch.", style = daylightSerif(45.sp, italic = true).copy(hyphens = Hyphens.Auto),
                color = b.TextPrimary, modifier = Modifier.semantics { heading() })
            Text("Wähle Themen, die dich interessieren. Sonare nutzt sie bei der Auswahl deiner Übungen.",
                style = daylightSerif(19.sp), color = b.TextSecondary)
        }
        FlowFooter("Beginnen", onStart, "flow_start")
    }
}

internal fun weightWord(percent: Int): String = when {
    percent >= 67 -> "stark"
    percent >= 34 -> "mittel"
    else -> "leise"
}

@Composable
private fun MixLight(chosen: List<LensOption>, weights: Map<String, Int>, onWeight: (String, Int) -> Unit, onNext: () -> Unit) {
    val b = PaletteB
    val steps = listOf("Leise" to 25, "Mittel" to 55, "Stark" to 85)
    Column(Modifier.fillMaxSize().testTag("flow_mix")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("THEMEN GEWICHTEN", style = DaylightLabel, color = b.AccentVioletLight)
            Text("Was möchtest du öfter üben?", style = daylightSerif(32.sp).copy(hyphens = Hyphens.Auto),
                color = b.TextPrimary, modifier = Modifier.semantics { heading() })
            Text("Stark gewichtete Themen kommen öfter vor.", color = b.TextSecondary, fontSize = 15.sp)
            chosen.forEach { o ->
                val w = (weights[o.id] ?: 50).coerceIn(0, 100)
                val shape = RoundedCornerShape(14.dp)
                Column(Modifier.fillMaxWidth().clip(shape).background(b.BgMid)
                    .border(1.dp, b.TextPrimary.copy(alpha = .14f), shape).padding(12.dp)
                    .testTag("mix_node_${o.id}"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(o.label, style = daylightSerif(23.sp), color = b.TextPrimary)
                    BoxWithConstraints {
                        val choices: @Composable (Modifier) -> Unit = { cell ->
                            steps.forEach { (name, value) ->
                                val on = name.lowercase() == weightWord(w)
                                Box(cell.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (on) b.AccentVioletLight else b.TextPrimary.copy(alpha = .08f))
                                    .selectable(on, role = Role.RadioButton, onClick = { onWeight(o.id, value) })
                                    .semantics { contentDescription = "${o.label}: $name" }.testTag("mix_${o.id}_$name")
                                    .padding(horizontal = 5.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(name, fontSize = 14.sp, color = if (on) b.BgBase else b.TextPrimary)
                                }
                            }
                        }
                        if (maxWidth < 250.dp || LocalDensity.current.fontScale > 1.25f) {
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                choices(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                choices(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        FlowFooter("Weiter", onNext, "mix_next")
    }
}

@Composable
private fun FlowReveal(fields: List<String>, lines: List<DayLine>, sentence: String?, onFinish: () -> Unit) {
    val b = PaletteB
    Column(Modifier.fillMaxSize().testTag("flow_reveal")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("DEIN MIX", style = DaylightLabel, color = b.AccentVioletLight)
            Text(if (fields.isEmpty()) "Ohne Themenwahl" else "Deine Themen.", style = daylightSerif(39.sp, italic = true),
                color = b.TextPrimary, modifier = Modifier.semantics { heading() })
            if (fields.isNotEmpty()) Text(fields.joinToString(" · "), style = daylightSerif(22.sp), color = b.TextPrimary)
            Text(if (fields.isEmpty()) "Du kannst später Themen ergänzen." else "Beispiele für Übungen mit deinen Themen:",
                color = b.TextSecondary, fontSize = 15.sp)
            if (!sentence.isNullOrBlank()) Text(sentence, style = daylightSerif(22.sp, italic = true),
                color = b.TextPrimary, modifier = Modifier.testTag("flow_sentence"))
            lines.forEach { line ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(b.TextPrimary.copy(alpha = .16f)))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(line.kind.uppercase(), color = b.AccentVioletLight, style = DaylightLabel)
                    Text(line.text, style = daylightSerif(22.sp).copy(hyphens = Hyphens.Auto), color = b.TextPrimary)
                }
            }
        }
        FlowFooter("Tag beginnen", onFinish, "flow_finish")
    }
}

@Composable
private fun FlowFooter(text: String, onClick: () -> Unit, tag: String) {
    Column(Modifier.fillMaxWidth().background(PaletteB.BgBase).padding(horizontal = 24.dp, vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(PaletteB.TextPrimary.copy(alpha = .16f)))
        Spacer(Modifier.height(8.dp))
        AppButton(text, onClick, tag = tag)
    }
}

/**
 * "Mein Mix" chip for Heute (UX idea 5): a quiet pill that opens the flow's dial. Placement in
 * the Heute header belongs to Lane J's file; this is the piece to drop in.
 */
@Composable
fun MeinMixChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
