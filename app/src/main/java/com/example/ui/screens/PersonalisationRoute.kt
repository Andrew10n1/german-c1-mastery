package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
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
    onSkip: (() -> Unit)? = null,
    /** True on first start: the setup steps (Ziel, Zeit, Startpunkt, Ton & Schrift) follow the mix. */
    withSetup: Boolean = false,
    onOpenPlacement: () -> Unit = {}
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
    val exam by viewModel.examEpochDay.collectAsStateWithLifecycle()
    val scale by viewModel.appTextScale.collectAsStateWithLifecycle()
    val remindersOn by viewModel.remindersEnabled.collectAsStateWithLifecycle()
    val hour by viewModel.reminderHour.collectAsStateWithLifecycle()
    var goal by rememberSaveable { mutableIntStateOf(20) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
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
        onSkip = onSkip,
        setupContent = if (!withSetup) null else { done ->
            FirstRunSetup(
                roomPhoto = options.firstOrNull { it.id in fields }?.photo ?: LensPhotoPool.first(),
                fieldWord = chosen.firstOrNull(),
                examEpochDay = exam,
                onExamEpochDay = viewModel::setExamEpochDay,
                goalMinutes = goal,
                onGoalMinutes = { goal = it; viewModel.setDailyGoal(it) },
                remindersEnabled = remindersOn,
                reminderHour = hour,
                onReminder = { on, h ->
                    viewModel.setRemindersEnabled(on)
                    viewModel.setReminderHour(h)
                    // Permission is asked here, at the moment the user picks a reminder hour.
                    if (on && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                textScale = scale,
                onTextScale = viewModel::setAppTextScale,
                tickSound = tick,
                onTickSound = viewModel::setDialTickSound,
                onOpenPlacement = onOpenPlacement,
                onFinish = done,
                showProgress = false
            )
        }
    )
}
