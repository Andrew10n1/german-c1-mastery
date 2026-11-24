package com.example.billing

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.ui.MainViewModel
import java.util.concurrent.Executors

/**
 * Compose holder for the billing client. One instance per Activity composition;
 * entitlement changes are pushed into MainViewModel so gating survives rotation.
 */
@Composable
fun rememberPremiumBilling(viewModel: MainViewModel): PremiumBillingManager {
    val billing = remember {
        val manager = PremiumBillingManager(
            context = viewModel.getApplication<Application>(),
            scope = kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob()
            ),
            onEntitlementChanged = { unlocked -> viewModel.setPremiumUnlocked(unlocked) }
        )
        manager.connect()
        manager
    }
    return billing
}
