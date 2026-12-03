package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.resource.Fachgebiet
import com.example.ui.MainViewModel

/**
 * Dein Deutsch route (3 Dec 2026, Instinct, lane I; UNCOMPILED until CI): adapts MainViewModel
 * (Lane M's Fachgebiet state) to [PersonalisationFlow]. Used for first start and from the Heute
 * chip and the Profil row. The first-day lines are built from the picks (reading, listening,
 * speaking); real item titles come from the ranking later.
 */
@Composable
fun PersonalisationRoute(
    viewModel: MainViewModel,
    onFinish: () -> Unit,
    onSkip: (() -> Unit)? = null
) {
    val fields by viewModel.contentFields.collectAsStateWithLifecycle()
    val weights by viewModel.contentFieldWeights.collectAsStateWithLifecycle()
    val tick by viewModel.dialTickSound.collectAsStateWithLifecycle()
    val options = remember {
        Fachgebiet.ALL.mapIndexed { i, f ->
            LensOption(f.id, f.labelDe, f.descriptionDe, LensPhotoPool[i % LensPhotoPool.size])
        }
    }
    val chosen = options.filter { it.id in fields }.map { it.label }
    val first = chosen.firstOrNull() ?: "dein Feld"
    val second = chosen.getOrNull(1) ?: first
    PersonalisationFlow(
        options = options,
        selected = fields,
        weights = weights,
        onToggle = viewModel::toggleContentField,
        onWeight = viewModel::setContentFieldWeight,
        dayLines = listOf(
            DayLine("08:10", "Lies: ein Text zu $first", "Lesen"),
            DayLine("12:30", "Hör: ein Gespräch zu $second", "Hören"),
            DayLine("19:00", "Sprich: dein Alltag in $first", "Sprechen")
        ),
        onFinish = onFinish,
        payoff = { "Heute: Texte und Gespräche zu ${it.label}" },
        soundEnabled = tick,
        sentence = personalSentence(chosen, emptyList(), null),
        onSkip = onSkip
    )
}
