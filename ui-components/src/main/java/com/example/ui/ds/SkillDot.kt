package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small colour dot that identifies a skill (Hören, Lesen, Sprechen, Schreiben). With one accent app-wide
 * (owner decision, 7 Dec 2026) this dot, the icon and the label are the only skill identity. It is
 * decorative: always put the skill's name next to it, it has no accessibility node of its own.
 */
@Composable
fun SkillDot(skill: SkillAccent, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(skill.dot))
}
