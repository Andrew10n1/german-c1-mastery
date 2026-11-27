package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette

/**
 * Three-screen intro (24-item list, item 18): one coherent idea per screen —
 * the situation, the seven phases, the daily evidence. No feature tour, no
 * carousel of settings: three sentences the product can keep.
 */
private data class OnboardingPage(
    val eyebrow: String,
    val headline: String,
    val body: String,
    val cta: String
)

private val onboardingPages = listOf(
    OnboardingPage(
        eyebrow = "WILLKOMMEN",
        headline = "Du trittst in eine Situation ein.",
        body = "Kein Dashboard, kein Punktefeld: Jeder Tag ist eine Mission aus dem echten deutschsprachigen Leben — ein Radiointerview, ein Amtstermin, ein Gespräch, das sich entwickelt.",
        cta = "Weiter"
    ),
    OnboardingPage(
        eyebrow = "DER ABLAUF",
        headline = "Ein Thema. Sieben Phasen.",
        body = "Vorhersagen, Verstehen, Sprache herausziehen, zuhören, selbst produzieren, korrigieren lassen, abrufen — die Bühnenleiste zeigt dir jederzeit, wo du stehst.",
        cta = "Weiter"
    ),
    OnboardingPage(
        eyebrow = "DER BEWEIS",
        headline = "Fortschritt wird gefühlt, nicht gamifiziert.",
        body = "Am Ende siehst du, was du heute bewiesen hast — ruhige Signale statt Konfetti. Einmal am Tag üben reicht; die Anwendung plant den Rest.",
        cta = "Sitzung beginnen"
    )
)

@Composable
fun OnboardingIntroScreen(
    onFinish: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var page by remember { mutableIntStateOf(0) }
    val current = onboardingPages[page]
    val isLast = page == onboardingPages.lastIndex

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .padding(DsSpace.lg)
            .testTag("onboarding_root"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                Text(
                    text = current.eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentFor(DsMood.PRIMARY),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = current.headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = current.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Stage dot rail: current page is the amber signal, rest are dim.
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            onboardingPages.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .size(if (index == page) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == page) palette.accentFor(DsMood.PRIMARY)
                            else palette.accentFor(DsMood.NEUTRAL).copy(alpha = 0.3f)
                        )
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs),
            modifier = Modifier.padding(top = DsSpace.md)
        ) {
            DsGlowButton(
                text = current.cta,
                onClick = { if (isLast) onFinish(false) else page += 1 },
                testTag = "onboarding_next"
            )
            DsGhostAction(
                text = "Überspringen",
                onClick = { onFinish(true) }
            )
        }
    }
}
