package com.example.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.pressScale

/**
 * Sonare Premium unlocks the full Goethe-C1 exam simulation. Offer names and
 * prices come from Google Play; the interface does not invent billing terms.
 *
 * Restyled 4 Dec 2026 (redesign worker 1, UNCOMPILED): Immersive backdrop with the exam
 * compass scene, flat glass rows, white pill CTA. Logic, texts and tags unchanged.
 */
@Composable
fun PaywallScreen(
    billing: PremiumBillingManager,
    onPurchase: (PremiumBillingManager.Offer) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offers by billing.offers.collectAsStateWithLifecycle()
    val unlocked by billing.premiumUnlocked.collectAsStateWithLifecycle()
    val pending by billing.pending.collectAsStateWithLifecycle()
    val error by billing.connectionError.collectAsStateWithLifecycle()
    val accent = SkillAccent.Pruefung

    LaunchedEffect(Unit) {
        billing.logPaywallShown()
    }

    var selectedProductId by remember(offers) {
        mutableStateOf(offers.firstOrNull()?.productId)
    }
    val selectedOffer = offers.firstOrNull { it.productId == selectedProductId }
        ?: offers.firstOrNull()

    ImmersiveBackdrop(accent = accent, modifier = modifier, decor = HeroDecor.Dots) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SkillScene(SceneKind.Pruefung, accent, Modifier.fillMaxWidth().height(176.dp))
            Text("SONARE PREMIUM", style = DaylightLabel, color = accent.glow)
            Text(
                "Die ganze Prüfung.\nEin klarer nächster Schritt.",
                style = TextStyle(fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
                color = Color.White,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Premium schaltet die volle C1-Modellprüfung frei: Lesen, Hören, Schreiben, Sprechen.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Immersive.Glass).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("DIE MODELLPRÜFUNG", style = DaylightLabel, color = accent.glow)
                listOf("Lesen", "Hören", "Schreiben", "Sprechen").forEachIndexed { index, section ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("0${index + 1}", style = MaterialTheme.typography.labelLarge, color = accent.glow)
                        Text(
                            section,
                            modifier = Modifier.weight(1f).padding(start = 16.dp),
                            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            if (unlocked) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Immersive.GoodDeep.copy(alpha = 0.55f)).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("PREMIUM AKTIV", style = DaylightLabel, color = Color.White.copy(alpha = 0.9f))
                    Text(
                        "Deine Modellprüfung ist freigeschaltet.",
                        style = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            } else {
                Text("ZUGANG WÄHLEN", style = DaylightLabel, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.semantics { heading() })
                if (offers.isEmpty()) {
                    Text(
                        error ?: "Angebote werden über Google Play geladen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (error == null) Color.White.copy(alpha = 0.8f) else Color(0xFFFFB3C6)
                    )
                } else {
                    offers.forEach { offer ->
                        val selected = offer.productId == selectedOffer?.productId
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 76.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else Immersive.Glass)
                                .pressScale { selectedProductId = offer.productId }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(if (selected) Color.White else Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = "Ausgewählt", tint = accent.deep, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    offer.title,
                                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (offer.isSubscription) "ABO" else "EINMALIGER KAUF",
                                    style = DaylightLabel,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            Text(offer.price, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                        }
                    }
                    val ctaEnabled = selectedOffer != null && !pending
                    Box(
                        Modifier.fillMaxWidth().height(60.dp).testTag("paywall_cta")
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color.White.copy(alpha = if (ctaEnabled) 1f else 0.4f))
                            .pressScale { if (ctaEnabled) selectedOffer?.let(onPurchase) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                pending -> "Google Play wird geöffnet …"
                                selectedOffer == null -> "Angebot auswählen"
                                else -> "Mit Google Play fortfahren"
                            },
                            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                            color = accent.deep
                        )
                    }
                    if (pending) {
                        Text(
                            "Der Kauf wird verarbeitet. Bitte schließe Google Play nicht.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                TextLink("Käufe wiederherstellen", enabled = !pending, onClick = onRestore)
            }

            TextLink(if (unlocked) "Schließen" else "Vielleicht später", enabled = !pending, onClick = onDismiss)
            Text(
                "Zahlung und Aboverwaltung über Google Play. Datenschutz und Impressum findest du im Profil.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

/** Plain text action, 48dp tall, centered, no outline. */
@Composable
private fun TextLink(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale { if (enabled) onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), color = Color.White.copy(alpha = if (enabled) 0.9f else 0.4f))
    }
}
