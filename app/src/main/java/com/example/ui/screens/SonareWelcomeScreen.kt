package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareGlow
import com.example.ui.ds.sonareSettle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak

/** Daily-goal choices on the welcome card (minutes). Stored through the existing daily-goal mechanism. */
internal val WELCOME_GOAL_OPTIONS = listOf(10, 20, 30)

/** Words under the numbers; plain German, no claims. */
internal fun welcomeGoalWord(minutes: Int): String = when (minutes) {
    10 -> "Locker"
    20 -> "Stetig"
    30 -> "Intensiv"
    else -> ""
}

/**
 * One-time Sonare introduction ("Tageslicht", 2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified).
 * No questionnaire, level selection or setup wall: the learner enters the live Heute experience with one
 * action. Same copy, tags and behaviour as before.
 *
 * 7 Dec 2026 (UX slice B8): editorial pass and an OPTIONAL daily-goal card (10 / 20 / 30 Minuten). Nothing is
 * pre-selected: when the learner picks a value, [onGoalChosen] is called with it just before [onStart]
 * (MainActivity routes it to MainViewModel.setDailyGoal, the same path the Profil goal knob uses); when they
 * pick nothing, the existing default stays and no call is made. The content scrolls on short screens.
 */
@Composable
fun SonareWelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    onGoalChosen: ((Int) -> Unit)? = null
) {
    val ivory = DaylightColors.Ivory
    var chosenGoal by remember { mutableStateOf<Int?>(null) }
    Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
        DaylightPhoto(
            imageRes = R.drawable.photo_heute_stuttgart,
            // 6 Dec 2026 (worker 3): the blue wash is gone; one accent (violet), never a blue tint.
            wash = listOf(0f to PaletteB.BgTop, 0.5f to Color.Transparent, 1f to Color.Transparent),
            scrim = listOf(
                0f to Color.Black.copy(alpha = 0.55f),
                0.45f to PaletteB.BgMid.copy(alpha = 0.40f),
                1f to PaletteB.BgBase.copy(alpha = 0.88f)
            ),
            modifier = Modifier.fillMaxSize()
        )
        val doorway = LocalEditorialCityFrame.current
        if (doorway != null) {
            // The Stuttgart photograph and its credit stay intact. The city camera enters through the
            // upper window only; the wordmark, goal choices and button remain in the foreground.
            EditorialCityWindow(doorway, Modifier.fillMaxWidth().height(238.dp), ink = PaletteB.BgBase,
                grade = .29f, exposeWitnessTag = false)
        }
        // 6 Dec 2026 (worker 3): no rings, arcs or glows; the graded photo and the serif typography carry
        // the first screen. A long fade into the base colour under the text keeps it legible.
        Box(
            modifier = Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.35f to Color.Transparent,
                    1f to PaletteB.BgBase.copy(alpha = 0.94f)
                )
            )
        )
        // Restrained violet bloom behind the wordmark: one soft light, no rings.
        Box(Modifier.fillMaxSize().sonareGlow(color = PaletteB.AccentViolet, alpha = 0.34f, centerX = 0.28f, centerY = 0.52f, radiusFraction = 0.62f))
        // Premium pass (12 Dec 2026): the first screen breathes - the living aurora drifts over the photo.
        com.example.ui.ds.SonareAurora(modifier = Modifier.fillMaxSize(), weightTop = 0.55f, intensity = 0.5f)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewport = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewport)
                    .padding(horizontal = 26.dp, vertical = 34.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom)
            ) {
                Row(
                    modifier = Modifier.sonareSettle(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_mark_section),
                        contentDescription = "Sonare Klangzeichen",
                        modifier = Modifier.size(42.dp)
                    )
                    Text(
                        text = "sonare",
                        style = daylightHero(72.sp),
                        color = ivory
                    )
                }
                Text(
                    text = "SPRACHEN FÜR DAS ECHTE LEBEN",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.85f),
                    modifier = Modifier.editorialEnter(1)
                )
                Text(
                    text = "Eine Sprache.\nEine neue Welt.",
                    style = daylightSerif(34.sp, italic = true).copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading),
                    color = ivory,
                    modifier = Modifier.editorialEnter(1)
                )
                Text(
                    text = "Geschichten, Kultur, echte Stimmen. Deutsch, das du im Leben nutzt.",
                    style = daylightSerif(18.sp, lineHeightEm = 1.25f).copy(hyphens = Hyphens.Auto),
                    color = ivory.copy(alpha = 0.8f),
                    modifier = Modifier.editorialEnter(2)
                )
                if (onGoalChosen != null) {
                    WelcomeGoalCard(
                        chosen = chosenGoal,
                        onChoose = { picked -> chosenGoal = if (chosenGoal == picked) null else picked },
                        modifier = Modifier.editorialEnter(3)
                    )
                }
                Spacer(Modifier.height(4.dp))
                com.example.ui.ds.AppButton(
                    text = "Sonare öffnen",
                    onClick = {
                        chosenGoal?.let { onGoalChosen?.invoke(it) }
                        onStart()
                    },
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    tag = "sonare_welcome_start",
                    modifier = Modifier.editorialEnter(4)
                )
                Text(
                    text = "EIN SCHRITT GENÜGT. DEIN LERNWEG ENTWICKELT SICH MIT DIR.",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.7f)
                )
                Text(
                    text = "FOTO: JULIAN HERZOG · CC BY 4.0",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.7f)
                )
            }
        }
        DaylightGrain(modifier = Modifier.matchParentSize())
    }
}

/** Optional goal card: three chips, none pre-selected, tap again to clear. */
@Composable
private fun WelcomeGoalCard(
    chosen: Int?,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("welcome_goal_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DEIN TAGESZIEL · OPTIONAL",
            style = DaylightLabel,
            color = ivory.copy(alpha = 0.85f)
        )
        Text(
            text = "Wie viele Minuten pro Tag?",
            style = daylightSerif(24.sp).copy(hyphens = Hyphens.Auto),
            color = ivory
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            WELCOME_GOAL_OPTIONS.forEach { minutes ->
                val on = chosen == minutes
                val chipShape = RoundedCornerShape(14.dp)
                // Premium pass: the choice lights up with an eased fill and a small lift, not a hard swap.
                val fill by androidx.compose.animation.animateColorAsState(
                    if (on) PaletteB.AccentViolet.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f), label = "goal_fill"
                )
                val rim by androidx.compose.animation.animateColorAsState(
                    if (on) PaletteB.AccentVioletLight else Color.White.copy(alpha = 0.14f), label = "goal_rim"
                )
                val lift by androidx.compose.animation.core.animateFloatAsState(if (on) 1.04f else 1f, label = "goal_lift")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .editorialPress(onClick = { onChoose(minutes) }, role = Role.RadioButton)
                        .semantics { selected = on }
                        .graphicsLayer { scaleX = lift; scaleY = lift }
                        .clip(chipShape)
                        .background(fill)
                        .border(1.dp, rim, chipShape)
                        .heightIn(min = 64.dp)
                        .padding(vertical = 8.dp)
                        .testTag("welcome_goal_$minutes"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$minutes Min",
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp, lineHeight = 22.sp),
                        color = if (on) PaletteB.AccentVioletLight else ivory
                    )
                    Text(
                        text = welcomeGoalWord(minutes),
                        style = DaylightLabel.copy(letterSpacing = 0.sp),
                        color = ivory.copy(alpha = 0.7f)
                    )
                }
            }
        }
        Text(
            text = "Du kannst das jederzeit im Profil ändern.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
            color = ivory.copy(alpha = 0.7f)
        )
    }
}
