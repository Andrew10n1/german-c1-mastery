package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsIconAction
import com.example.ui.icons.AppIcon

/**
 * Weakness-led editorial cover — the session opening (29 Nov 2026,
 * innovation run; recon `files/innovation/recon-opening-motion.md` §A4).
 *
 * The first screen of a fresh session, before the first beat: the lesson's
 * real German sentence as hero (large serif), the pillar + phase kicker
 * (the cover's dateline), one short "why this step" line naming the real
 * weakness (session objective, else controller reason, else dominant error
 * archetype), the session meta line, and one action — "Beginnen". No beat
 * title, no "Warum dieser Schritt?" label, no briefing copy: the sentence
 * leads, the way a magazine cover leads with its headline. No progress bar,
 * no controls row, no waveform, no bottom "Weiter": the cover IS the first
 * screen.
 *
 * This is a WEAKNESS-LED cover: title + art alone is below the bar. If the
 * weakness data is absent, the cover shows the sentence + session objective
 * — never a generic splash. If no art exists, the cover is typographic:
 * hero art comes only from the beat's own `anchorImageUrl` (with its
 * credit, via [TopicImageWithCredit]'s own both-or-nothing rule) or the
 * beat's `visualSceneType` key art via [SceneStageBackdrop] — never a
 * placeholder, never stock, never invented imagery.
 *
 * Motion: the hero sentence and the Beginnen button are FULLY LEGIBLE on
 * frame one — no entrance animation on them, ever. Under reduced motion
 * the cover appears instantly with no entrance animation at all; in full
 * motion, at most a single short (≤ [Motion.ENTER_MS]) opacity settle of
 * the non-text art layer. Dismissal is a tap, never a timed auto-advance.
 *
 * Shown only on a fresh start (see the gate in [SessionPlayerScreen]);
 * never on resume. The cover owns its own minimal exit, on the same
 * `onExitToHome` path as the session header it replaces while it is up.
 */
@Composable
fun SessionCover(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    heroSentence: String,
    totalBeats: Int,
    etaMinutes: Int,
    onBegin: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    stepTitles: List<String> = emptyList()
) {
    // 2 Dec 2026 daylight redesign: a place photograph (no people, no mascot) graded like the
    // Heute cover, the lesson sentence as a large serif headline, the four parts of the session
    // as a lit course, and one cream pill button. Test tags are unchanged.
    val ivory = com.example.ui.ds.DaylightColors.Ivory
    val objective = beat.sessionObjectiveDe?.takeIf { it.isNotBlank() }
    val reason = beat.controllerReason.takeIf { it.isNotBlank() }
    val archetypeLabel = controlState.dominantErrorArchetype?.labelDe?.takeIf { it.isNotBlank() }
    val whyLine: String? = objective
        ?: reason
        ?: archetypeLabel?.let { "Wichtigste Korrektur: $it" }

    val kicker = buildString {
        append(beat.targetPillar.shortLabel.uppercase())
        beat.sessionPhase?.let { append(" · ${it.labelDe}") }
    }
    val photos = listOf(
        com.example.ui.ds.DaylightPlaces.hamburg,
        com.example.ui.ds.DaylightPlaces.heidelberg,
        com.example.ui.ds.DaylightPlaces.rothenburg,
        com.example.ui.ds.DaylightPlaces.berlin
    )
    val photo = photos[kotlin.math.abs(beat.targetPillar.name.hashCode()) % photos.size]
    val parts = totalBeats.coerceAtLeast(1)

    Box(modifier = modifier.fillMaxSize().testTag("session_cover").background(com.example.ui.ds.DaylightColors.Night)) {
        com.example.ui.ds.DaylightPhoto(
            imageRes = photo,
            focusY = 0.5f,
            wash = listOf(0f to Color(0xFF3A2660), 0.5f to Color(0xFFC2506A), 1f to Color(0xFFFFA064)),
            scrim = listOf(
                0f to Color(0xFF14081E).copy(alpha = 0.55f),
                0.35f to Color(0xFF14081E).copy(alpha = 0.35f),
                0.7f to Color(0xFF08040A).copy(alpha = 0.88f),
                1f to Color(0xFF08040A).copy(alpha = 0.97f)
            ),
            modifier = Modifier.fillMaxSize()
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DsIconAction(
                    icon = AppIcon.CHEVRON_LEFT,
                    contentDescription = "Sitzung verlassen",
                    onClick = onExit,
                    modifier = Modifier.testTag("session_cover_exit"),
                    size = 48.dp
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(text = kicker, style = com.example.ui.ds.DaylightLabel, color = ivory.copy(alpha = 0.85f))
                Spacer(Modifier.height(12.dp))
                Text(
                    text = heroSentence,
                    style = com.example.ui.ds.daylightSerif(36.sp, italic = true),
                    color = ivory,
                    modifier = Modifier.testTag("session_cover_hero")
                )
                whyLine?.let {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = it,
                        style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.25f),
                        color = ivory.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("session_cover_why")
                    )
                }
                Spacer(Modifier.height(22.dp))
                // 2 Dec 2026, Instinct (lane A): vertical step rail. First step is current (brass dot),
                // the rest are next. One composed screen: photo, title, minutes, rail, start.
                Text(
                    text = "≈ $etaMinutes min  ·  $parts ${if (parts == 1) "Schritt" else "Schritte"}",
                    style = com.example.ui.ds.DaylightLabel,
                    color = ivory.copy(alpha = 0.8f),
                    modifier = Modifier.testTag("session_cover_meta")
                )
                Spacer(Modifier.height(16.dp))
                val rail = stepTitles.filter { it.isNotBlank() }.take(6)
                rail.forEachIndexed { i, title ->
                    val current = i == 0
                    Row(
                        modifier = Modifier.fillMaxWidth().height(36.dp).testTag("session_cover_step_$i"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (current) 12.dp else 8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (current) Color(0xFFF1C987) else ivory.copy(alpha = 0.35f))
                        )
                        Spacer(Modifier.width(if (current) 14.dp else 16.dp))
                        Text(
                            text = title,
                            style = com.example.ui.ds.daylightSerif(17.sp, lineHeightEm = 1.2f),
                            color = if (current) ivory else ivory.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                if (stepTitles.size > rail.size) {
                    Text(
                        text = "+ ${stepTitles.size - rail.size} weitere",
                        style = com.example.ui.ds.DaylightLabel,
                        color = ivory.copy(alpha = 0.55f),
                        modifier = Modifier.padding(start = 26.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
            // The one action. Never animated, never timed.
            Row(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(com.example.ui.ds.DaylightColors.Cream)
                    .clickable(role = Role.Button, onClick = onBegin)
                    .testTag("session_cover_begin"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "Beginnen", style = com.example.ui.ds.DaylightButtonText, color = com.example.ui.ds.DaylightColors.Ink)
                Spacer(Modifier.width(8.dp))
                Text(text = "→", style = com.example.ui.ds.DaylightButtonText, color = com.example.ui.ds.DaylightColors.Ink)
            }
        }
    }
}
