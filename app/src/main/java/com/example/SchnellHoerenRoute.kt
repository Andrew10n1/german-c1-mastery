package com.example

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * One feature, one route file: the pattern for new screens, so MainActivity stops growing and parallel branches
 * stop colliding in it. The route reads only what it needs through plain lambdas (no ViewModel type leaks in).
 * Behind [Feature.SCHNELL_HOEREN]: a stray navigate() must not reach it while it is off.
 */
internal fun NavGraphBuilder.schnellHoerenRoute(
    onBack: () -> Unit,
    onMiss: (wrong: String, correct: String) -> Unit,
) {
    composable(ROUTE_SCHNELL_HOEREN) {
        if (!FeatureFlags.isEnabled(Feature.SCHNELL_HOEREN)) {
            LaunchedEffect(Unit) { onBack() }
            return@composable
        }
        com.example.ui.screens.SchnellHoerenScreen(onBack = onBack, onMiss = onMiss)
    }
}
