package com.example.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Paywall for the premium unlock. Shows the Play offers fetched from the store;
 * restore covers reinstalls. Pricing text comes from Play, never hardcoded.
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("German C1 Mastery Premium", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Alle Lektionen, Sprechtrainer und Vertiefungen freischalten — einmal kaufen oder im Abo.",
            style = MaterialTheme.typography.bodyMedium
        )

        if (unlocked) {
            Card(colors = CardDefaults.cardColors()) {
                Text(
                    "Premium ist aktiv. Danke!",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            offers.forEach { offer ->
                Card(
                    colors = CardDefaults.cardColors(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(offer.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (offer.isSubscription) "Abo · ${offer.price}" else "Einmalkauf · ${offer.price}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(onClick = { onPurchase(offer) }) {
                            Text(if (offer.isSubscription) "Abonnieren" else "Kaufen")
                        }
                    }
                }
            }
            if (offers.isEmpty()) {
                Text(
                    error ?: "Lade Angebote …",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onRestore) { Text("Käufe wiederherstellen") }
        }
        TextButton(onClick = onDismiss) { Text("Vielleicht später") }
        Text(
            "Zahlung über Google Play. Datenschutzerklärung und Impressum sind in Profile → Rechtliches.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
