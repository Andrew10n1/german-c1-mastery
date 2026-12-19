package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.resource.Fachgebiet
import com.example.ui.MainViewModel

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
    val first = chosen.firstOrNull()
    val second = chosen.getOrNull(1) ?: first
    PersonalisationFlow(
        options = options,
        selected = fields,
        weights = weights,
        onToggle = viewModel::toggleContentField,
        onWeight = viewModel::setContentFieldWeight,
        dayLines = if (first == null) emptyList() else listOf(
            DayLine("", "Ein Text zum Thema $first", "Lesen"),
            DayLine("", "Ein Gespräch zum Thema $second", "Hören"),
            DayLine("", "Erzähl etwas zum Thema $first", "Sprechen")
        ),
        onFinish = onFinish,
        payoff = { "Thema: ${it.label}" },
        soundEnabled = tick,
        onSkip = onSkip
    )
}
