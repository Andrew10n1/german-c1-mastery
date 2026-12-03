package com.example.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.screens.DaylightProfileHeader
import com.example.ui.screens.DaylightProfilePage
import com.example.ui.screens.DaylightSectionHeader
import com.example.ui.screens.daylightGlassSurface
import com.example.ui.screens.daylightNightPalette
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Sonare Premium unlocks the full Goethe-C1 exam simulation. Offer names and
 * prices come from Google Play; the interface does not invent billing terms.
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
    val palette = daylightNightPalette(LocalVibePalette.current)

    LaunchedEffect(Unit) {
        billing.logPaywallShown()
    }

    var selectedProductId by remember(offers) {
        mutableStateOf(offers.firstOrNull()?.productId)
    }
    val selectedOffer = offers.firstOrNull { it.productId == selectedProductId }
        ?: offers.firstOrNull()

    DaylightProfilePage(modifier = modifier) {
        DaylightProfileHeader(kicker = "Sonare", title = "Premium", subtitle = null)
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Text(
                "Die ganze Prüfung.\nEin klarer nächster Schritt.",
                style = com.example.ui.ds.daylightSerif(30.sp, italic = true),
                color = palette.textPrimary
            )
            Text(
                "Premium schaltet die volle C1-Modellprüfung frei: Lesen, Hören, Schreiben, Sprechen.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .daylightGlassSurface(28.dp)
                    .padding(DsSpace.lg),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("DIE MODELLPRÜFUNG", style = com.example.ui.ds.DaylightLabel, color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.85f))
                listOf("Lesen", "Hören", "Schreiben", "Sprechen").forEachIndexed { index, section ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "0${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            section,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = DsSpace.md),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            if (unlocked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp))
                        .border(
                            1.dp,
                            palette.primaryAccent.copy(alpha = 0.65f),
                            RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp)
                        )
                        .padding(DsSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    Text("PREMIUM AKTIV", style = com.example.ui.ds.DaylightLabel, color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.85f))
                    Text(
                        "Deine Modellprüfung ist freigeschaltet.",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                }
            } else {
                DaylightSectionHeader(title = "ZUGANG WÄHLEN")
                if (offers.isEmpty()) {
                    Text(
                        error ?: "Angebote werden über Google Play geladen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (error == null) palette.textSecondary else palette.warningRed
                    )
                } else {
                    offers.forEach { offer ->
                        val selected = offer.productId == selectedOffer?.productId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .clip(RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp))
                                .background(if (selected) palette.primaryAccent.copy(alpha = 0.10f) else palette.cardSurface)
                                .border(
                                    1.dp,
                                    if (selected) palette.primaryAccent else palette.borderStroke,
                                    RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp)
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedProductId = offer.productId
                                }
                                .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    offer.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (offer.isSubscription) "ABO" else "EINMALIGER KAUF",
                                    style = com.example.ui.ds.DaylightLabel,
                                    color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.85f)
                                )
                            }
                            Text(
                                offer.price,
                                style = com.example.ui.ds.daylightSerif(22.sp),
                                color = com.example.ui.ds.DaylightColors.Ivory
                            )
                        }
                    }
                    val ctaEnabled = selectedOffer != null && !pending
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("paywall_cta")
                            .clip(RoundedCornerShape(28.dp))
                            .background(com.example.ui.ds.DaylightColors.Cream.copy(alpha = if (ctaEnabled) 1f else 0.4f))
                            .clickable(enabled = ctaEnabled, role = Role.Button) { selectedOffer?.let(onPurchase) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                pending -> "Google Play wird geöffnet …"
                                selectedOffer == null -> "Angebot auswählen"
                                else -> "Mit Google Play fortfahren"
                            },
                            style = androidx.compose.ui.text.TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = com.example.ui.ds.DaylightColors.Ink
                        )
                    }
                    if (pending) {
                        Text(
                            "Der Kauf wird verarbeitet. Bitte schließe Google Play nicht.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                com.example.ui.ds.DsButton(
                    text = "Käufe wiederherstellen",
                    onClick = onRestore,
                    tone = com.example.ui.ds.DsButtonTone.Text,
                    enabled = !pending
                )
            }

            com.example.ui.ds.DsButton(
                text = if (unlocked) "Schließen" else "Vielleicht später",
                onClick = onDismiss,
                tone = com.example.ui.ds.DsButtonTone.Text,
                enabled = !pending
            )
            Text(
                "Zahlung und Aboverwaltung über Google Play. Datenschutz und Impressum findest du im Profil.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}
