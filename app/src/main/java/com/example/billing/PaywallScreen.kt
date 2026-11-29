package com.example.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Paywall for the premium unlock. Shows the Play offers fetched from the store;
 * restore covers reinstalls. Pricing text comes from Play, never hardcoded.
 *
 * Set like an editorial subscription page (directive §3.7): headline, what you
 * get, price, one action. No auroraWash, no crest, no glow, no urgency theatre
 * (§1.6, §4.2 — the wash and the shimmer crest were deleted 29 Nov 2026).
 */
@Composable
fun PaywallScreen(
    billing: PremiumBillingManager,
    onPurchase: (PremiumBillingManager.Offer) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offers by billing.offers.collectAsState()
    val unlocked by billing.premiumUnlocked.collectAsState()
    val error by billing.connectionError.collectAsState()
    val palette = LocalVibePalette.current

    androidx.compose.runtime.LaunchedEffect(Unit) {
        billing.logPaywallShown()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        // Headline + what you get. One offer set below, one action per offer.
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            Text(
                "Premium",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.primaryAccent
            )
            Text(
                "German C1 Mastery Premium",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                "Alle Lektionen, Sprechtrainer und Vertiefungen freischalten — einmal kaufen oder im Abo.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        if (unlocked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp))
                    .background(palette.cardSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Text(
                    "Premium ist aktiv. Danke!",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryAccent
                )
                Text(
                    "Dein Zugang bleibt dauerhaft in diesem Konto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            offers.forEach { offer ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp))
                        .background(palette.cardSurface.copy(alpha = 0.85f))
                        .border(
                            1.dp,
                            palette.primaryAccent.copy(alpha = 0.25f),
                            RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Text(
                        offer.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        if (offer.isSubscription) "Abo · ${offer.price}" else "Einmalkauf · ${offer.price}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    DsGlowButton(
                        text = if (offer.isSubscription) "Abonnieren" else "Kaufen",
                        onClick = { onPurchase(offer) }
                    )
                }
            }
            if (offers.isEmpty()) {
                Text(
                    error ?: "Lade Angebote …",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            TextButton(onClick = onRestore) {
                Text("Käufe wiederherstellen", color = palette.textSecondary)
            }
        }
        TextButton(onClick = onDismiss) {
            Text("Vielleicht später", color = palette.textSecondary)
        }
        Text(
            "Zahlung über Google Play. Datenschutzerklärung und Impressum sind in Profile → Rechtliches.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}
