package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.AppButton
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif

/** Daily-goal choices on the welcome card (minutes). Stored through the existing daily-goal mechanism. */
internal val WELCOME_GOAL_OPTIONS = listOf(10, 20, 30)

/** Words under the numbers; plain German, no claims. */
internal fun welcomeGoalWord(minutes: Int): String = when (minutes) {
    10 -> "Locker"
    20 -> "Stetig"
    30 -> "Intensiv"
    else -> ""
}

/** An asset-free aperture. Only the drawing reads depth; controls never transform with it. */
internal fun Modifier.sonareAperture(depth: () -> Float = { 0f }, strength: Float = 1f): Modifier = drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind
    val b = PaletteB
    val d = depth().coerceIn(0f, 1f)
    val unit = minOf(size.width, size.height)
    val width = unit * (0.45f + 0.10f * d)
    val height = unit * 0.72f
    val x = size.width - width * .91f - unit * .12f * d
    val y = unit * .06f
    val halo = Offset(x + width * .60f, y + height * .30f)
    drawRect(Brush.radialGradient(listOf(b.AccentViolet.copy(alpha = .42f * strength), Color.Transparent), halo, unit * .70f))
    // The opaque face of each nearer plane cuts across the lit edge behind it.
    repeat(3) { plane ->
        val inset = plane * unit * (.045f + .025f * d)
        val left = x + inset
        val top = y + inset * .72f
        val face = Size(width - inset * .26f, height - inset * .80f)
        val radius = CornerRadius(unit * .065f)
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(b.AccentViolet.copy(alpha = strength * (.31f - .08f * plane)), Color.Transparent),
                start = Offset(left + face.width, top), end = Offset(left, top + face.height)
            ), topLeft = Offset(left, top), size = face, cornerRadius = radius
        )
        if (plane < 2) {
            drawRoundRect(
                color = b.AccentVioletLight.copy(alpha = strength * (.39f - .09f * plane)),
                topLeft = Offset(left, top), size = face, cornerRadius = radius, style = Stroke(1.dp.toPx())
            )
        }
        // On the front plane the slit is the only hard light, rather than another outline.
        if (plane == 1) {
            val lipX = left + face.width * .36f
            val lipY = top + face.height * .29f
            val lipSize = Size(face.width * .83f, face.height * .68f)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(b.BgBase, b.BgMid), lipX, lipX + lipSize.width),
                topLeft = Offset(lipX, lipY), size = lipSize, cornerRadius = radius
            )
            drawLine(b.AccentVioletLight.copy(alpha = .72f * strength), Offset(lipX, lipY + radius.y),
                Offset(lipX, lipY + lipSize.height * .6f), strokeWidth = 1.dp.toPx())
        }
    }
    drawRect(Brush.verticalGradient(0f to Color.Transparent, .48f to Color.Transparent, 1f to b.BgBase,
        endY = minOf(size.height, unit * 1.05f)))
}

/** Opens the app in one action. A goal is written only if the learner chooses one and enters. */
@Composable
fun SonareWelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    onGoalChosen: ((Int) -> Unit)? = null
) {
    val ivory = DaylightColors.Ivory
    var chosenGoal by rememberSaveable { mutableStateOf<Int?>(null) }
    Box(modifier.fillMaxSize().background(PaletteB.BgBase)) {
        val doorway = LocalEditorialCityFrame.current
        if (doorway != null) {
            EditorialCityWindow(doorway, Modifier.fillMaxWidth().height(238.dp), ink = PaletteB.BgBase,
                grade = .57f, exposeWitnessTag = false)
        }
        Box(Modifier.matchParentSize().sonareAperture(strength = if (doorway == null) 1f else .78f))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Image(painterResource(R.drawable.ic_launcher_mark_section), null, Modifier.size(28.dp))
                    Text("sonare", style = daylightHero(33.sp), color = ivory)
                }
                Spacer(Modifier.height(38.dp))
                Text("SPRACHEN FÜR DAS ECHTE LEBEN", style = DaylightLabel, color = ivory.copy(alpha = .88f))
                Text("Eine Sprache.\nEine neue Welt.",
                    style = daylightSerif(42.sp, italic = true).copy(hyphens = Hyphens.Auto), color = ivory,
                    modifier = Modifier.semantics { heading() })
                Text("Geschichten, Kultur, echte Stimmen.", style = daylightSerif(18.sp, lineHeightEm = 1.25f),
                    color = ivory.copy(alpha = .84f))
                if (onGoalChosen != null) {
                    Spacer(Modifier.height(8.dp))
                    WelcomeGoalCard(chosenGoal, { picked -> chosenGoal = if (chosenGoal == picked) null else picked })
                }
            }
            Column(Modifier.fillMaxWidth().background(PaletteB.BgBase).padding(horizontal = 24.dp, vertical = 12.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(ivory.copy(alpha = .16f)))
                Spacer(Modifier.height(10.dp))
                AppButton("Sonare öffnen", onClick = {
                    chosenGoal?.let { onGoalChosen?.invoke(it) }
                    onStart()
                }, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, tag = "sonare_welcome_start")
            }
        }
    }
}

/** A single optional selection. Selecting the same item again clears it without writing a goal. */
@Composable
private fun WelcomeGoalCard(chosen: Int?, onChoose: (Int) -> Unit) {
    val b = PaletteB
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(b.BgMid)
        .border(1.dp, b.TextPrimary.copy(alpha = .16f), shape).padding(14.dp).testTag("welcome_goal_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("TAGESZIEL · OPTIONAL", style = DaylightLabel, color = b.AccentVioletLight)
        Text("Wie viele Minuten pro Tag?", style = daylightSerif(24.sp), color = b.TextPrimary)
        BoxWithConstraints {
            val choices: @Composable (Modifier) -> Unit = { choiceModifier ->
                WELCOME_GOAL_OPTIONS.forEach { minutes ->
                    val on = chosen == minutes
                    val chip = RoundedCornerShape(12.dp)
                    Column(choiceModifier.heightIn(min = 56.dp).clip(chip)
                        .background(if (on) b.AccentVioletLight else b.TextPrimary.copy(alpha = .08f))
                        .toggleable(on, role = Role.Checkbox, onValueChange = { onChoose(minutes) })
                        .testTag("welcome_goal_$minutes").padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val ink = if (on) b.BgBase else b.TextPrimary
                        Text("$minutes Min", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp, lineHeight = 22.sp), color = ink)
                        Text(welcomeGoalWord(minutes), style = DaylightLabel.copy(letterSpacing = 0.sp), color = ink)
                    }
                }
            }
            if (maxWidth < 260.dp || LocalDensity.current.fontScale > 1.25f) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { choices(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { choices(Modifier.weight(1f)) }
            }
        }
        Text("Jederzeit im Profil änderbar.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = b.TextSecondary)
    }
}
