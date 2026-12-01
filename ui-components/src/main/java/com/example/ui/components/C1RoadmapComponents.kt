package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.C1Pillar

fun pillarIcon(pillar: C1Pillar): ImageVector = when (pillar) {
    C1Pillar.NOMINALISIERUNG -> Icons.Rounded.AccountTree
    C1Pillar.KONJUNKTIV -> Icons.Rounded.Forum
    C1Pillar.SATZGEFUEGE -> Icons.Rounded.Hub
    C1Pillar.NOMEN_VERB,
    // D7 (29 Nov 2026): the collocation patterns share NOMEN_VERB's icon.
    C1Pillar.ADJEKTIV_NOMEN,
    C1Pillar.VERB_ADVERB -> Icons.Rounded.Extension
    C1Pillar.MODALPARTIKELN -> Icons.Rounded.AutoAwesome
    C1Pillar.RHETORIK -> Icons.Rounded.Gavel
}

