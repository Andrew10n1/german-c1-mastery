package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.components.visuallearning.MascotTyping

/**
 * Fux, the fox, in the few moments where he has a role (owner decision relayed 3 Dec 2026,
 * Instinct): first run (welcome), lesson done (coach debrief), streak milestones (Heute), plus
 * the existing empty Heute queue. Compact size only, no terminal, no speech. His colours stay
 * whatever MascotTyping uses; colour is decided at the end. UNCOMPILED until CI.
 */
@Composable
internal fun FoxMoment(tag: String, modifier: Modifier = Modifier) {
    // A wrapper node carries the moment tag, so MascotTyping keeps its own "mascot_typing" tag.
    Box(modifier = modifier.testTag(tag).semantics { contentDescription = "Fux" }) {
        MascotTyping(showTerminal = false, compact = true)
    }
}

/** Streak days that earn a fox moment on Heute. Never for a zero or ordinary streak. */
internal fun foxStreakMilestone(streakDays: Int): Boolean = streakDays == 3 || streakDays == 7 || streakDays == 30
