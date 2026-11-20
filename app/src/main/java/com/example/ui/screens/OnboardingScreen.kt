package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ContextTrack
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
import com.example.ui.theme.tactilePressScale

@Composable
fun OnboardingScreen(
    initialTheme: AppVibeTheme,
    initialTrack: ContextTrack?,
    initialGoalMinutes: Int,
    onPreviewTheme: (AppVibeTheme) -> Unit,
    onCompleteStartSession: (AppVibeTheme, ContextTrack?, Int) -> Unit,
    onCompleteExploreHub: (AppVibeTheme, ContextTrack?, Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current

    var selectedTheme by remember(initialTheme) { mutableStateOf(initialTheme) }
    var selectedGoalMinutes by remember(initialGoalMinutes) { mutableIntStateOf(initialGoalMinutes) }

    AmbientVibeBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Day 0 Pill + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PulsingStatusDot(color = palette.primaryAccent, size = 7.dp)
                        Text(
                            text = "TAG 1 · START BEI 0",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                    }
                }

                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkip()
                    },
                    modifier = Modifier.testTag("onboarding_skip_btn")
                ) {
                    Text(
                        text = "Überspringen",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textSecondary
                    )
                }
            }

            // Brand Logo Hero Showcase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(92.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(24.dp),
                            spotColor = palette.primaryAccent.copy(alpha = 0.45f)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, palette.primaryAccent.copy(alpha = 0.55f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.c1_studio_logo_1795162594270),
                        contentDescription = "German C1 Studio Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "Willkommen im C1 Studio",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Dein persönlicher Start bei 0: visueller Lektions-Flow, Gemini Live-Gespräche & präzise Aussprache-Diagnostik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // 1. Cockpit Style Selection
            LuxuryGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. WÄHLE DEIN STUDIO-THEME",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppVibeTheme.entries.forEach { theme ->
                            val isSelected = theme == selectedTheme
                            val spec = paletteForVibe(theme)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTheme = theme
                                        onPreviewTheme(theme)
                                    }
                                    .tactilePressScale(0.96f)
                                    .testTag("onboarding_theme_${theme.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) spec.primaryAccent else palette.elevatedSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) spec.primaryAccent else palette.borderStroke
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) contentColorOnAccent(spec.primaryAccent) else spec.primaryAccent
                                            )
                                    )
                                    Text(
                                        text = theme.shortChip,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) contentColorOnAccent(spec.primaryAccent) else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Controller Auto-Rotation Overview (No forced choice!)
            LuxuryGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_autorotate_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. ALLTAGS- & BERUFSWELTEN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.secondaryAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingStatusDot(color = palette.secondaryAccent, size = 6.dp)
                                Text(
                                    text = "Auto-Rotation aktiv",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryAccent
                                )
                            }
                        }
                    }

                    Text(
                        text = "Du musst dich nicht festlegen: Der Controller rotiert automatisch zwischen allen 4 Welten — im Cockpit kannst du bei Bedarf eine Welt manuell fixieren.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContextTrack.entries.forEach { track ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = palette.elevatedSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("onboarding_track_badge_${track.id}")
                            ) {
                                Text(
                                    text = track.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Daily Goal Selection
            LuxuryGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = palette.tertiaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "3. TÄGLICHES LERNZIEL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.tertiaryAccent
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 15, 25, 35).forEach { mins ->
                            val isSelected = mins == selectedGoalMinutes
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedGoalMinutes = mins
                                    }
                                    .tactilePressScale(0.96f)
                                    .testTag("onboarding_goal_$mins"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) palette.tertiaryAccent else palette.elevatedSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) palette.tertiaryAccent else palette.borderStroke
                                )
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) contentColorOnAccent(palette.tertiaryAccent) else palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 11.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Ready Checklist Pill (0 XP / 0 Streaks / Clean Baseline)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, palette.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Alles startet frisch bei 0 XP & 0% — dein Lernfortschritt wächst ab deiner ersten Antwort in Echtzeit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            // Action Buttons
            val startInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCompleteStartSession(selectedTheme, initialTrack, selectedGoalMinutes)
                },
                interactionSource = startInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = contentColorOnAccent(palette.primaryAccent)
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .tactilePressScale(interactionSource = startInteraction)
                    .testTag("onboarding_start_btn")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Bei 0 starten · Session 1",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCompleteExploreHub(selectedTheme, initialTrack, selectedGoalMinutes)
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.borderStroke),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePressScale()
                    .testTag("onboarding_explore_btn")
            ) {
                Text(
                    text = "Erst Studio-Übersicht öffnen",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
