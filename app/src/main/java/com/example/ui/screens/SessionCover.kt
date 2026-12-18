package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState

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
 * placeholder, never stock, never invented imagery. The parent stage may
 * supply a continuous abstract scene without changing the lesson or its media.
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
    val ivory = Color.White
    val objective = SessionPlayerTransitions.visibleBeatObjective(beat)
    val reason = SessionPlayerTransitions.visibleBeatReason(beat)
    val archetypeLabel = controlState.dominantErrorArchetype?.labelDe?.takeIf { it.isNotBlank() }
    val whyLine: String? = objective
        ?: reason
        ?: archetypeLabel?.let { "Wichtigste Korrektur: $it" }

    val kicker = buildString {
        append(beat.targetPillar.shortLabel.uppercase())
        beat.sessionPhase?.let { append(" · ${it.labelDe}") }
    }
    val parts = totalBeats.coerceAtLeast(1)

    // Immersive night stage (4 Dec 2026, worker 4, UNCOMPILED): skill-coloured backdrop with glows instead of the
    // drawn rising-path line. Accent follows the pillar by name; unknown pillars use Lesen. No photo, no people.
    val pillarName = beat.targetPillar.name.uppercase()
    val accent = when {
        pillarName.contains("HOER") || pillarName.contains("LISTEN") -> com.example.ui.ds.SkillAccent.Hoeren
        pillarName.contains("SCHREIB") || pillarName.contains("WRIT") -> com.example.ui.ds.SkillAccent.Schreiben
        pillarName.contains("SPRECH") || pillarName.contains("SPEAK") -> com.example.ui.ds.SkillAccent.Sprechen
        else -> com.example.ui.ds.SkillAccent.Lesen
    }
    val shellDrawsStage = LocalSessionDepthStage.current
    val compact = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 355
    val coverContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onExit)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 10.dp)
                        .semantics { contentDescription = "Sitzung verlassen" }
                        .testTag("session_cover_exit"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = ivory,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Zurück", style = com.example.ui.ds.DaylightLabel, color = ivory.copy(alpha = 0.92f))
                }
            }
            // Violet atmosphere behind the headline: a restrained radial glow on a non-text layer, settling
            // in once (rememberSonareFill honours LocalSonareReveal; frozen renders show the end state).
            val glow = com.example.ui.ds.rememberSonareFill(1f, durationMs = 600)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .drawBehind {
                        if (shellDrawsStage) return@drawBehind
                        drawRect(
                            Brush.radialGradient(
                                listOf(
                                    com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.34f * glow),
                                    com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.10f * glow),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.28f, size.height * 0.5f),
                                radius = size.width * 1.05f
                            )
                        )
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.width(28.dp).height(1.5.dp)
                            .background(com.example.ui.ds.PaletteB.AccentVioletLight)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(text = kicker, style = com.example.ui.ds.DaylightLabel, color = ivory.copy(alpha = 0.85f))
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = heroSentence,
                    style = com.example.ui.ds.daylightSerif(if (compact) 33.sp else 44.sp, lineHeightEm = 1.06f),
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 3.dp).testTag("session_cover_step_$i"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "0${i + 1}",
                            style = com.example.ui.ds.DaylightLabel.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                            color = if (current) accent.glow else ivory.copy(alpha = 0.72f),
                            modifier = Modifier.width(30.dp)
                        )
                        Text(
                            text = title,
                            style = com.example.ui.ds.daylightSerif(17.sp, lineHeightEm = 1.2f),
                            color = if (current) ivory else ivory.copy(alpha = 0.78f),
                            maxLines = if (compact) 3 else 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                if (stepTitles.size > rail.size) {
                    Text(
                        text = "+ ${stepTitles.size - rail.size} weitere",
                        style = com.example.ui.ds.DaylightLabel,
                        color = ivory.copy(alpha = 0.75f),
                        modifier = Modifier.padding(start = 30.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
            // The one action. Never animated, never timed.
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                com.example.ui.ds.ImmersiveButton("Beginnen", onBegin, "session_cover_begin", accent = accent)
            }
        }
    }
    val coverModifier = modifier.testTag("session_cover")
    if (shellDrawsStage) Box(coverModifier.fillMaxSize()) { coverContent() }
    else com.example.ui.ds.ImmersiveBackdrop(accent, coverModifier, com.example.ui.ds.HeroDecor.Dots, coverContent)
}
