package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.visuallearning.MascotTyping
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.ds.SceneStageBackdrop
import com.example.ui.icons.AppIcon
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion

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
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val sceneType = beat.personalizedExercise?.visualSceneType
    val hasAnchorArt = !beat.anchorImageUrl.isNullOrBlank() && !beat.anchorImageCreditDe.isNullOrBlank()
    // Anchor art first; the scene's key art is the alternative, not a layer
    // on top of it.
    val sceneArtType = if (hasAnchorArt) null else sceneType
    val hasArt = hasAnchorArt || sceneArtType != null

    // Non-text chrome only: the art layer settles once, briefly. The hero
    // sentence and the button never animate; under reduced motion there is
    // no entrance animation at all (alpha starts at its target).
    val artAlpha = remember(hasArt) { Animatable(if (!hasArt) 1f else 0f) }
    LaunchedEffect(hasArt) {
        if (hasArt) {
            artAlpha.animateTo(
                1f,
                tween(
                    durationMillis = Motion.ENTER_MS,
                    easing = Motion.easeEnter
                )
            )
        }
    }

    // The one "why this step" line — all real repo content, nothing invented:
    // the session objective first, else the controller's reason for this
    // beat, else the dominant error archetype (the "Wichtigste Korrektur"
    // line reuses the completion card's own wording,
    // DailyBeatTransferCards.kt). One line only — the cover is a magazine
    // cover, not a briefing; the second and third lines never render.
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

    Box(modifier = modifier.fillMaxSize().testTag("session_cover")) {
        // Full-bleed scene key art behind the cover, scrimmed by the
        // backdrop itself (G9 legibility contract); only when there is no
        // credited anchor image.
        if (sceneArtType != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = artAlpha.value }
            ) {
                SceneStageBackdrop(
                    sceneType = sceneArtType,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
                verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                // Quiet close affordance — the cover's own minimal exit, the
                // same "Sitzung verlassen" path as the hidden session header.
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                // Credited anchor hero band (16:9). TopicImageWithCredit
                // renders only when both image and credit exist; otherwise
                // the cover stays typographic — no placeholder.
                if (hasAnchorArt) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = artAlpha.value }
                    ) {
                        TopicImageWithCredit(
                            imageUrl = beat.anchorImageUrl,
                            creditDe = beat.anchorImageCreditDe,
                            creditUrl = null,
                            imageModifier = Modifier.aspectRatio(16f / 9f),
                            contentDescription = beat.title
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    // Hero sentence — large serif, fully legible on frame one.
                    // The beat title is gone: the kicker (pillar · phase)
                    // already orients the cover, and the hero sentence IS
                    // the lesson's sentence — a second German line above it
                    // was a duplicate headline, not orientation.
                    Text(
                        text = heroSentence,
                        style = DsArticleTitle.copy(fontSize = 30.sp, lineHeight = 38.sp),
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("session_cover_hero")
                    )
                }

                // Why this step, why now, for this learner — the intelligent
                // part of the cover, in one short line. No "Warum dieser
                // Schritt?" label: the line itself is the reason, and a
                // label over a single line is chrome.
                whyLine?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("session_cover_why")
                    )
                }

                // Session meta — the header's own format, once.
                Text(
                    text = "TEIL 1 / ${totalBeats.coerceAtLeast(1)}  ·  ≈ $etaMinutes min",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary
                )
            }

                // Session companion (29 Nov 2026): Fux types beside the
                // session meta — a greeting, not a loader. No entrance
                // animation: he is fully legible on frame one like the hero
                // sentence; the typing loop is ambient. Reduced motion was
                // removed on purpose on 2 Dec 2026, so it does not stop for it.
                // 2 Dec 2026 (Instinct, audit G2): no code terminal on the
                // cover, compact companion only.
                MascotTyping(
                    modifier = Modifier.padding(top = DsSpace.sm),
                    showTerminal = false,
                    compact = true
                )

            // The one action. Never animated, never timed.
            DsGlowButton(
                text = "Beginnen",
                onClick = onBegin,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
                mood = DsMood.PRIMARY,
                testTag = "session_cover_begin"
            )
        }
    }
}
