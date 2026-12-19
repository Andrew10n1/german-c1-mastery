package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.renderAnimationsStatic
import kotlin.math.PI
import kotlin.math.atan2

/**
 * "Das Objektiv" (3 Dec 2026, Instinct, lane I; UNCOMPILED until CI): a rotary picker. Turn the
 * tick ring and the city photo inside the lens crossfades to the next option; tap the lens (or
 * the button) to add or remove it. Multi-select. Reusable for Fachgebiet, Interessen and
 * Sprachstil: callers pass [LensOption]s and own the selection set (Lane M's Fachgebiet data:
 * id = Fachgebiet.id, label = labelDe, sub = descriptionDe, selected = contentFields,
 * onToggle = MainViewModel.toggleContentField).
 *
 * Accessible fallback: the dial exposes TalkBack actions (nächste/vorige/auswählen) and a
 * "Als Liste" switch shows the same options as plain checkbox rows.
 * Photos: licensed DaylightPlaces only. Colours: PaletteB tokens only.
 */
data class LensOption(
    val id: String,
    val label: String,
    val sub: String = "",
    @DrawableRes val photo: Int
)

/** Licensed city photos in rotation order (Stuttgart/Esslingen go first once they land). */
val LensPhotoPool: List<Int> = listOf(
    DaylightPlaces.esslingen,
    DaylightPlaces.koeln,
    DaylightPlaces.dortmund,
    DaylightPlaces.hamburg,
    DaylightPlaces.heidelberg,
    DaylightPlaces.berlin,
    DaylightPlaces.rothenburg
)

private const val STEP_DEG = 30f

@Composable
fun ObjektivPicker(
    kicker: String,
    headline: String,
    options: List<LensOption>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    unitLabel: String = "Feld",
    doneLabel: String = "Weiter",
    onDone: (() -> Unit)? = null,
    /** Live payoff line for the focused option (UX idea 1), e.g. "Heute: 2 Lesetexte zu Antrieb". */
    payoff: ((LensOption) -> String)? = null,
    /** Soft click per stop; default off. playSoundEffect honours the system touch-sound setting. */
    soundEnabled: Boolean = false,
    inPersonalisation: Boolean = false
) {
    if (options.isEmpty()) return
    val b = PaletteB
    val haptic = LocalHapticFeedback.current
    var focus by rememberSaveable { mutableIntStateOf(0) }
    // 5 Dec 2026 (worker 3, audit D3): the list is the default, the dial is the optional alternative.
    var listMode by rememberSaveable { mutableStateOf(true) }
    val n = options.size
    val current = options[Math.floorMod(focus, n)]
    val isOn = current.id in selected

    val view = androidx.compose.ui.platform.LocalView.current
    fun turn(by: Int) {
        focus += by
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (soundEnabled) view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
    }

    BoxWithConstraints(modifier.fillMaxSize().then(
        if (inPersonalisation) Modifier else Modifier.background(b.BgBase)
    )) {
        val dialAvailable = maxWidth >= 340.dp && maxHeight >= 440.dp && LocalDensity.current.fontScale <= 1.25f
        val showList = listMode || !dialAvailable
        if (!inPersonalisation) {
            FirstRunArtworkWindow(height = 158.dp, grade = .80f)
            Box(Modifier.matchParentSize().sonareAperture(strength = .46f))
        }
        Column(Modifier.fillMaxSize().testTag("objektiv_picker")) {
            if (showList) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp).testTag("objektiv_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Column(Modifier.padding(top = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(kicker.uppercase(), style = DaylightLabel, color = b.AccentVioletLight)
                            Text(headline, style = daylightSerif(34.sp), color = b.TextPrimary,
                                modifier = Modifier.semantics { heading() })
                            if (inPersonalisation) Text("Änderungen gelten sofort.", color = b.TextSecondary, fontSize = 15.sp)
                        }
                    }
                    items(options, key = { it.id }) { o ->
                        val on = o.id in selected
                        val shape = RoundedCornerShape(14.dp)
                        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(shape).background(b.BgMid)
                            .border(1.dp, if (on) b.AccentVioletLight else b.TextPrimary.copy(alpha = .16f), shape)
                            .toggleable(on, role = Role.Checkbox, onValueChange = { onToggle(o.id) })
                            .testTag("objektiv_topic_${o.id}").padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(o.label, style = daylightSerif(23.sp), color = b.TextPrimary)
                                if (o.sub.isNotBlank()) Text(o.sub, fontFamily = InterDaylightFamily,
                                    fontSize = 14.sp, color = b.TextSecondary)
                            }
                            if (on) Text("✓", color = b.AccentVioletLight, fontSize = 20.sp,
                                modifier = Modifier.clearAndSetSemantics {})
                        }
                    }
                    item { Spacer(Modifier.size(2.dp)) }
                }
            } else {
                Text(kicker.uppercase(), style = DaylightLabel, color = b.AccentVioletLight,
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Dial(options, focus, selected, onTurn = { turn(it) }, onTap = { onToggle(current.id) }, unitLabel = unitLabel)
                }
                if (payoff != null) Text(payoff(current), style = daylightSerif(18.sp, italic = true),
                    color = b.TextPrimary, textAlign = TextAlign.Center, maxLines = 2,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("objektiv_payoff"))
            }
            Column(Modifier.fillMaxWidth().background(b.BgBase).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (dialAvailable) {
                    AppButton(if (showList) "Als Objektiv" else "Als Liste", { listMode = !listMode },
                        style = AppButtonStyle.Tertiary, tag = "objektiv_list_toggle")
                }
                if (!showList) {
                    AppButton(if (isOn) "Thema entfernen" else "Thema hinzufügen", { onToggle(current.id) },
                        style = AppButtonStyle.Secondary, tag = "objektiv_primary")
                }
                if (onDone != null) AppButton(doneLabel, onDone, tag = if (showList) "objektiv_primary" else "objektiv_done")
            }
        }
    }
}

@Composable
private fun Dial(
    options: List<LensOption>,
    focus: Int,
    selectedIds: Set<String>,
    onTurn: (Int) -> Unit,
    onTap: () -> Unit,
    unitLabel: String
) {
    val b = PaletteB
    val n = options.size
    val idx = Math.floorMod(focus, n)
    val current = options[idx]
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    val ring by animateFloatAsState(
        targetValue = focus * STEP_DEG,
        animationSpec = if (live) spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "objektiv_ring"
    )
    var acc by remember { mutableStateOf(0f) }
    val on = current.id in selectedIds

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp)
            .padding(vertical = 8.dp)
            .pointerInput(n) {
                detectDragGestures { change, _ ->
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val a1 = atan2(change.position.y - c.y, change.position.x - c.x)
                    val a0 = atan2(change.previousPosition.y - c.y, change.previousPosition.x - c.x)
                    var d = (a1 - a0) * 180f / PI.toFloat()
                    if (d > 180f) d -= 360f
                    if (d < -180f) d += 360f
                    acc += d
                    while (acc >= STEP_DEG) { acc -= STEP_DEG; onTurn(1) }
                    while (acc <= -STEP_DEG) { acc += STEP_DEG; onTurn(-1) }
                    change.consume()
                }
            }
            .semantics {
                role = Role.Checkbox
                semSelected = on
                stateDescription = "${current.label}, $unitLabel ${idx + 1} von $n, ${if (on) "gewählt" else "nicht gewählt"}"
                customActions = listOf(
                    CustomAccessibilityAction("Nächstes $unitLabel") { onTurn(1); true },
                    CustomAccessibilityAction("Voriges $unitLabel") { onTurn(-1); true },
                    CustomAccessibilityAction(if (on) "Entfernen" else "Hinzufügen") { onTap(); true }
                )
            }
            .testTag("objektiv_dial"),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.fillMaxWidth(0.92f).aspectRatio(1f), contentAlignment = Alignment.Center) {
            // Tick ring, rotates with the turn.
            Canvas(Modifier.fillMaxSize().rotate(ring)) {
                val r = size.minDimension / 2f
                val ticks = 48
                for (i in 0 until ticks) {
                    val long = i % 4 == 0
                    rotate(i * (360f / ticks)) {
                        drawLine(
                            color = if (long) b.AccentVioletLight.copy(alpha = 0.7f) else b.AccentVioletLight.copy(alpha = 0.22f),
                            start = Offset(center.x, center.y - r + 2.dp.toPx()),
                            end = Offset(center.x, center.y - r + (if (long) 10.dp.toPx() else 6.dp.toPx())),
                            strokeWidth = if (long) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            // Fixed marker at 12 o'clock.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(8.dp)
                    .background(b.GlowLavender, CircleShape)
            )
            // Lens: photo crossfades per option, label on top.
            Box(
                modifier = Modifier
                    .fillMaxSize(0.8f)
                    .clip(CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onTap)
                    .testTag("objektiv_lens"),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = current.photo, animationSpec = if (live) androidx.compose.animation.core.tween(220) else snap(), label = "objektiv_photo", modifier = Modifier.fillMaxSize()) { res ->
                    DaylightPhoto(
                        imageRes = res,
                        focusY = 0.55f,
                        wash = listOf(0f to b.BgMid, 1f to b.BgTop),
                        scrim = listOf(
                            0f to b.BgBase.copy(alpha = 0.0f),
                            0.4f to b.BgBase.copy(alpha = 0.45f),
                            1f to b.BgBase.copy(alpha = 0.78f)
                        ),
                        brightness = 1.3f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Crossfade(targetState = current.label, animationSpec = if (live) androidx.compose.animation.core.tween(140) else snap(), label = "objektiv_label") { label ->
                        Text(
                            label,
                            style = daylightSerif(if (label.length > 14) 32.sp else 46.sp),
                            color = b.TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(
                        (if (on) "✓  " else "") + "$unitLabel ${idx + 1} von $n".uppercase(),
                        style = DaylightLabel,
                        // Render 4 Dec: the label sat on the photo at low contrast; now white on a dark chip.
                        color = androidx.compose.ui.graphics.Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = if (on) 0.70f else 0.55f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
