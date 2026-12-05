package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.example.ui.ds.pressScale
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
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
    soundEnabled: Boolean = false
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(b.BgTop, b.BgMid, b.BgBase)))
            .padding(horizontal = 22.dp, vertical = 28.dp)
            .testTag("objektiv_picker")
    ) {
        Text(kicker.uppercase(), style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.88f))
        Spacer(Modifier.size(10.dp))
        Text(headline, style = daylightSerif(44.sp), color = b.TextPrimary)

        if (listMode) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .testTag("objektiv_list")
            ) {
                items(options, key = { it.id }) { o ->
                    val on = o.id in selected
                    Row(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .background(if (on) b.AccentVioletLight.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                            .clickable(role = Role.Checkbox) { onToggle(o.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .semantics { semSelected = on; stateDescription = if (on) "Gewählt" else "Nicht gewählt" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(o.label, style = daylightSerif(26.sp), color = if (on) b.AccentVioletLight else b.TextPrimary)
                            if (o.sub.isNotBlank()) {
                                Text(o.sub, fontFamily = InterDaylightFamily, fontSize = 13.sp, color = b.TextSecondary.copy(alpha = 0.7f))
                            }
                        }
                        if (on) Text("✓", color = b.AccentVioletLight, fontSize = 20.sp)
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Dial(
                    options = options,
                    focus = focus,
                    selectedIds = selected,
                    onTurn = { turn(it) },
                    onTap = { onToggle(current.id) },
                    unitLabel = unitLabel
                )
            }
        }

        if (payoff != null && !listMode) {
            Crossfade(targetState = payoff(current), label = "objektiv_payoff") { line ->
                Text(
                    line,
                    style = daylightSerif(21.sp, italic = true),
                    color = b.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("objektiv_payoff")
                )
            }
        }
        if (selected.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            Text("GEWÄHLT", style = DaylightLabel, color = b.TextSecondary.copy(alpha = 0.6f))
            Spacer(Modifier.size(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("objektiv_chosen"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                options.filter { it.id in selected }.forEach { o ->
                    Text(
                        o.label,
                        fontFamily = InterDaylightFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = b.InkOnLight,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(b.TextPrimary)
                            .clickable { onToggle(o.id) }
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(Modifier.size(14.dp))
        Text(
            if (listMode) "ALS OBJEKTIV" else "ALS LISTE",
            style = DaylightLabel,
            color = b.AccentVioletLight,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Switch) { listMode = !listMode }
                .padding(top = 14.dp)
                .testTag("objektiv_list_toggle")
        )

        val primaryLabel = when {
            listMode -> doneLabel
            isOn -> "${current.label} entfernen"
            else -> "${current.label} hinzufügen"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(if (isOn && !listMode) com.example.ui.ds.Immersive.Glass else androidx.compose.ui.graphics.Color.White)
                .pressScale {
                    if (listMode) onDone?.invoke() else onToggle(current.id)
                }
                .testTag("objektiv_primary"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                primaryLabel,
                fontFamily = InterDaylightFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = if (isOn && !listMode) androidx.compose.ui.graphics.Color.White else com.example.ui.ds.Immersive.Ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
        if (!listMode && onDone != null && selected.isNotEmpty()) {
            Text(
                doneLabel.uppercase(),
                style = DaylightLabel.copy(fontWeight = FontWeight.Bold),
                color = com.example.ui.ds.Immersive.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(b.AccentVioletLight)
                    .pressScale { onDone() }
                    .padding(vertical = 15.dp)
                    .testTag("objektiv_done")
            )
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
    val ring by animateFloatAsState(
        targetValue = focus * STEP_DEG,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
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
                val ticks = 72
                for (i in 0 until ticks) {
                    val long = i % 6 == 0
                    rotate(i * (360f / ticks)) {
                        drawLine(
                            color = if (long) b.AccentVioletLight else b.AccentVioletLight.copy(alpha = 0.55f),
                            start = Offset(center.x, center.y - r + 2.dp.toPx()),
                            end = Offset(center.x, center.y - r + (if (long) 14.dp.toPx() else 8.dp.toPx())),
                            strokeWidth = if (long) 3.dp.toPx() else 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            // Fixed marker at 12 o'clock.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(18.dp)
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
                Crossfade(targetState = current.photo, label = "objektiv_photo", modifier = Modifier.fillMaxSize()) { res ->
                    DaylightPhoto(
                        imageRes = res,
                        focusY = 0.55f,
                        wash = listOf(0f to b.BgMid, 1f to b.BgTop),
                        scrim = listOf(
                            0f to b.BgBase.copy(alpha = 0.0f),
                            0.55f to b.BgBase.copy(alpha = 0.25f),
                            1f to b.BgBase.copy(alpha = 0.55f)
                        ),
                        brightness = 1.3f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Crossfade(targetState = current.label, label = "objektiv_label") { label ->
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
