package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.AdaptiveProductionPreparationState
import com.example.ui.screens.CoachHomeScreen
import com.example.ui.screens.ControllerCenterScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SessionPlayerScreen
import com.example.ui.screens.LearningOutcomesScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpeakHomeScreen
import com.example.ui.screens.LessonLibraryScreen
import com.example.ui.screens.RepoUnitStudioScreen
import com.example.ui.icons.AppIcon
import com.example.ui.icons.VibeIconSet
import com.example.ui.theme.DockDestinationSpec
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlinx.coroutines.delay

const val ROUTE_HUB = "hub"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_SPEAK = "speak"
const val ROUTE_OUTCOMES = "outcomes"
const val ROUTE_PROFILE = "profile"
const val ROUTE_CONTROLLER = "controller"
const val ROUTE_LIBRARY = "library"
const val ROUTE_LIBRARY_UNIT = "library/unit/{unitId}"
const val ROUTE_SESSION = "session?startIndex={startIndex}"

private fun topDestinationsFor(iconSet: VibeIconSet) = listOf(
    DockDestinationSpec(
        route = ROUTE_HUB,
        label = "Learn",
        selectedIcon = iconSet.icons.getValue(AppIcon.LEARN),
        unselectedIcon = iconSet.icons.getValue(AppIcon.LEARN),
        testTag = "nav_hub"
    ),
    DockDestinationSpec(
        route = ROUTE_EXPLORE,
        label = "Explore",
        selectedIcon = iconSet.icons.getValue(AppIcon.EXPLORE),
        unselectedIcon = iconSet.icons.getValue(AppIcon.EXPLORE),
        testTag = "nav_explore"
    ),
    DockDestinationSpec(
        route = ROUTE_SPEAK,
        label = "Speak",
        selectedIcon = iconSet.icons.getValue(AppIcon.SPEAK),
        unselectedIcon = iconSet.icons.getValue(AppIcon.SPEAK),
        testTag = "nav_speak"
    ),
    DockDestinationSpec(
        route = ROUTE_OUTCOMES,
        label = "Progress",
        selectedIcon = iconSet.icons.getValue(AppIcon.PROGRESS),
        unselectedIcon = iconSet.icons.getValue(AppIcon.PROGRESS),
        testTag = "nav_progress"
    )
)

private val TopLevelRouteSet = setOf(
    ROUTE_HUB,
    ROUTE_EXPLORE,
    ROUTE_SPEAK,
    ROUTE_OUTCOMES,
    ROUTE_PROFILE
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val rootViewModel: MainViewModel = viewModel()
            val vibeTheme by rootViewModel.vibeTheme.collectAsStateWithLifecycle()
            GermanC1Theme(vibeTheme = vibeTheme) {
                GermanC1AppRoot(viewModel = rootViewModel)
            }
        }
    }
}

@Composable
fun GermanC1AppRoot(
    viewModel: MainViewModel = viewModel()
) {
    val controlState by viewModel.controlState.collectAsStateWithLifecycle()
    val vibeTheme by viewModel.vibeTheme.collectAsStateWithLifecycle()
    val spontaneousEvalState by viewModel.spontaneousEvalState.collectAsStateWithLifecycle()
    val situationEvalState by viewModel.situationEvalState.collectAsStateWithLifecycle()
    val adaptiveProductionEval by viewModel.adaptiveProductionEval.collectAsStateWithLifecycle()
    val adaptiveProductionPreparation by viewModel.adaptiveProductionPreparation.collectAsStateWithLifecycle()
    val postSessionAdaptation by viewModel.postSessionAdaptation.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val speakingRecordings by viewModel.speakingRecordings.collectAsStateWithLifecycle()
    val learningObservations by viewModel.learningObservations.collectAsStateWithLifecycle()
    val generatedContentVersions by viewModel.generatedContentVersions.collectAsStateWithLifecycle()
    val recordingActionError by viewModel.recordingActionError.collectAsStateWithLifecycle()
    val generatedContentActionError by viewModel.generatedContentActionError.collectAsStateWithLifecycle()
    val exploreUiState by viewModel.exploreState.collectAsStateWithLifecycle()
    val contentInterests by viewModel.contentInterests.collectAsStateWithLifecycle()
    val learnerProfile by viewModel.learnerProfile.collectAsStateWithLifecycle()
    val learnerDataDeletionError by viewModel.learnerDataDeletionError.collectAsStateWithLifecycle()
    val offlineAssessmentQueue by viewModel.offlineAssessmentQueue.collectAsStateWithLifecycle()
    val offlineAssessmentQueueError by viewModel.offlineAssessmentQueueError.collectAsStateWithLifecycle()
    val aiOrchestrationState by viewModel.aiOrchestrationState.collectAsStateWithLifecycle()
    val lastPruneCount by viewModel.lastPruneCount.collectAsStateWithLifecycle()
    var pendingAutoStartSession by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isFocusedSubScreen = currentRoute?.startsWith("session") == true || currentRoute == ROUTE_CONTROLLER || currentRoute == ROUTE_LIBRARY || currentRoute == ROUTE_LIBRARY_UNIT
    val activePreparation = when (val preparation = adaptiveProductionPreparation) {
        is AdaptiveProductionPreparationState.Loading ->
            preparation.takeIf { it.taskId == controlState?.activeAdaptiveTask?.taskId }
        is AdaptiveProductionPreparationState.Error ->
            preparation.takeIf { it.taskId == controlState?.activeAdaptiveTask?.taskId }
        else -> null
    }
    val isPreparingAdaptiveTask = activePreparation is AdaptiveProductionPreparationState.Loading
    val adaptiveTaskPreparationError = (activePreparation as? AdaptiveProductionPreparationState.Error)?.message

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_HUB) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSubScreen(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun popOrGoHome() {
        if (!navController.popBackStack()) {
            navigateTop(ROUTE_HUB)
        }
    }

    val state = controlState
    if (state == null) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    val palette = LocalVibePalette.current
    val topDestinations = remember(palette.iconSet) {
        topDestinationsFor(palette.iconSet)
    }
    if (!onboardingCompleted) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = palette.canvasBg
        ) { innerPadding ->
            OnboardingScreen(
                initialTheme = vibeTheme,
                initialTrack = if (state.isAutoRotateTrack) null else state.selectedContextTrack,
                initialGoalMinutes = state.dailyGoalMinutes,
                onPreviewTheme = { theme -> viewModel.selectVibeTheme(theme) },
                onCompleteStartSession = { theme, track, mins ->
                    viewModel.prepareNewSession()
                    pendingAutoStartSession = true
                    viewModel.completeOnboarding(theme, track, mins)
                },
                onCompleteExploreHub = { theme, track, mins ->
                    pendingAutoStartSession = false
                    viewModel.completeOnboarding(theme, track, mins)
                },
                onSkip = {
                    pendingAutoStartSession = false
                    viewModel.skipOnboarding()
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    LaunchedEffect(onboardingCompleted, pendingAutoStartSession) {
        if (onboardingCompleted && pendingAutoStartSession) {
            pendingAutoStartSession = false
            openSubScreen("session?startIndex=0")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = palette.canvasBg,
            bottomBar = {
                if (!useNavigationRail && !isFocusedSubScreen) {
                    FloatingDockNavigationBar(
                        destinations = topDestinations,
                        currentRoute = currentRoute,
                        onSelect = { route -> navigateTop(route) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isFocusedSubScreen) {
                    NavigationRail(
                        containerColor = palette.dockSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        val selectedFg = contentColorOnAccent(palette.primaryAccent)
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = selectedFg,
                                    selectedTextColor = palette.primaryAccent,
                                    indicatorColor = palette.primaryAccent,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HUB,
                    enterTransition = {
                        val targetRoute = targetState.destination.route
                        if (targetRoute in TopLevelRouteSet && initialState.destination.route in TopLevelRouteSet) {
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                        } else {
                            slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 10 } +
                                fadeIn(tween(280, easing = FastOutSlowInEasing))
                        }
                    },
                    exitTransition = {
                        val targetRoute = targetState.destination.route
                        if (targetRoute in TopLevelRouteSet && initialState.destination.route in TopLevelRouteSet) {
                            fadeOut(tween(150))
                        } else {
                            fadeOut(tween(220))
                        }
                    },
                    popEnterTransition = {
                        val initialRoute = initialState.destination.route
                        if (initialRoute in TopLevelRouteSet && targetState.destination.route in TopLevelRouteSet) {
                            fadeIn(tween(220))
                        } else {
                            fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.98f, animationSpec = tween(280))
                        }
                    },
                    popExitTransition = {
                        val initialRoute = initialState.destination.route
                        if (initialRoute in TopLevelRouteSet && targetState.destination.route in TopLevelRouteSet) {
                            fadeOut(tween(150))
                        } else {
                            slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it / 10 } +
                                fadeOut(tween(210))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HUB) {
                        CoachHomeScreen(
                            controlState = state,
                            learningObservations = learningObservations,
                            isAdaptiveTaskPreparing = isPreparingAdaptiveTask,
                            adaptiveTaskPreparationError = adaptiveTaskPreparationError,
                            onSelectDuration = { minutes -> viewModel.setDailyGoal(minutes) },
                            onStartSession = { minutes ->
                                viewModel.startSessionWithDuration(minutes) {
                                    openSubScreen("session?startIndex=0")
                                }
                            },
                            onOpenController = { openSubScreen(ROUTE_CONTROLLER) },
                            onOpenLibrary = { openSubScreen(ROUTE_LIBRARY) }
                        )
                    }

                    composable(ROUTE_CONTROLLER) { controllerEntry ->
                        var launchPending by remember(controllerEntry) { mutableStateOf(false) }
                        var launchRequestId by remember(controllerEntry) { mutableIntStateOf(0) }
                        var launchTimedOut by remember(controllerEntry) { mutableStateOf(false) }

                        LaunchedEffect(adaptiveTaskPreparationError) {
                            if (adaptiveTaskPreparationError != null && launchPending) {
                                launchPending = false
                                launchRequestId++
                            }
                        }
                        LaunchedEffect(launchPending) {
                            if (launchPending) {
                                // The ViewModel can return without invoking onReady on a preparation failure.
                                delay(60_000L)
                                launchPending = false
                                launchRequestId++
                                launchTimedOut = true
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { popOrGoHome() },
                                    modifier = Modifier.testTag("controller_back_btn")
                                ) { Text("← Zurück") }
                                Text("Controller", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                            }
                            ControllerCenterScreen(
                                controlState = state,
                                selectedVibeTheme = vibeTheme,
                                aiOrchestrationState = aiOrchestrationState,
                                lastPruneCount = lastPruneCount,
                                onSelectVibeTheme = viewModel::selectVibeTheme,
                                onSelectContextTrack = viewModel::selectContextTrack,
                                onRunAiOptimizer = viewModel::runAiCurriculumOptimizer,
                                onRunParetoPruneSweep = viewModel::runParetoPruneSweep,
                                onRestorePrunedItem = viewModel::restorePrunedItem,
                                // Legacy parameter name: this starts the configured session, not a separate repair mode.
                                onLaunchMistakeRepair = {
                                    if (!launchPending && !isPreparingAdaptiveTask) {
                                        launchPending = true
                                        launchTimedOut = false
                                        launchRequestId++
                                        val requestId = launchRequestId
                                        viewModel.startSessionWithDuration(state.dailyGoalMinutes) {
                                            if (launchPending && launchRequestId == requestId) {
                                                launchPending = false
                                                // Ignore callbacks after leaving this controller visit.
                                                if (navController.currentBackStackEntry == controllerEntry) {
                                                    openSubScreen("session?startIndex=0")
                                                }
                                            }
                                        }
                                    }
                                },
                                isSessionPreparing = launchPending || isPreparingAdaptiveTask,
                                sessionPreparationError = adaptiveTaskPreparationError ?: if (launchTimedOut) {
                                    "Die Vorbereitung hat zu lange gedauert. Bitte später erneut versuchen."
                                } else null,
                                onSelectStrategy = viewModel::setStrategyMode,
                                onUpdateDailyGoal = viewModel::setDailyGoal,
                                onResetTelemetry = { viewModel.resetDiagnostics(reopenOnboarding = false) },
                                onSetCommanderEnabled = viewModel::setCommanderEnabled,
                                onPinFocusPillar = viewModel::pinFocusPillarInCommander,
                                onToggleBeatType = viewModel::toggleBeatTypeInCommander,
                                onSetAudioSpeed = viewModel::setCommanderAudioSpeed,
                                onSetDifficultyOffset = viewModel::setCommanderDifficultyOffset,
                                onResetCommanderAutopilot = viewModel::resetCommanderToAutopilot,
                                resourceState = exploreUiState,
                                onRefreshResources = viewModel::refreshExploreResources,
                                onMoveSessionBeat = viewModel::moveSessionBeat,
                                onRemoveSessionBeat = viewModel::removeSessionBeat,
                                onAddSessionBeat = viewModel::addSessionBeat,
                                onResetSessionQueue = viewModel::resetSessionQueue,
                                onRegenerateSessionQueue = viewModel::regenerateSessionQueue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    composable(ROUTE_EXPLORE) {
                        ExploreScreen(
                            state = exploreUiState,
                            interestTopics = contentInterests,
                            onRefresh = viewModel::refreshExploreResources
                        )
                    }

                    composable(ROUTE_LIBRARY) {
                        LessonLibraryScreen(
                            units = viewModel.getAllRepoUnits(),
                            onOpenUnit = { unit -> openSubScreen("library/unit/${unit.id}") },
                            onBack = ::popOrGoHome
                        )
                    }

                    composable(
                        route = ROUTE_LIBRARY_UNIT,
                        arguments = listOf(navArgument("unitId") { type = NavType.StringType })
                    ) { entry ->
                        val unit = entry.arguments?.getString("unitId")?.let(viewModel::getExactRepoUnitById)
                        if (unit == null) {
                            LessonLibraryScreen(
                                units = viewModel.getAllRepoUnits(),
                                onOpenUnit = { selected -> openSubScreen("library/unit/${selected.id}") },
                                onBack = ::popOrGoHome
                            )
                        } else {
                            LaunchedEffect(unit.id) { viewModel.resetSituationEval() }
                            RepoUnitStudioScreen(
                                unit = unit,
                                activeContextTrack = state.selectedContextTrack,
                                situationEvalState = situationEvalState,
                                onSelectContextTrack = viewModel::selectContextTrack,
                                onStepCompleted = viewModel::recordRepoUnitStep,
                                onEvaluateSituationReply = { title, prompt, objective, reply, pillar ->
                                    viewModel.evaluateSituationReply(title, prompt, objective, reply, pillar)
                                },
                                onResetSituationEval = viewModel::resetSituationEval,
                                onBack = ::popOrGoHome
                            )
                        }
                    }

                    composable(ROUTE_SPEAK) {
                        SpeakHomeScreen(controlState = state)
                    }

                    composable(
                        route = ROUTE_SESSION,
                        arguments = listOf(
                            navArgument("startIndex") {
                                type = NavType.IntType
                                defaultValue = 0
                            }
                        )
                    ) { backStack ->
                        val startIndex = backStack.arguments?.getInt("startIndex") ?: 0
                        SessionPlayerScreen(
                            controlState = state,
                            initialBeatIndex = startIndex,
                            spontaneousEvalState = spontaneousEvalState,
                            situationEvalState = situationEvalState,
                            adaptiveProductionEvalState = adaptiveProductionEval,
                            postSessionAdaptation = postSessionAdaptation,
                            onBeatCompleted = { exId, beat ->
                                viewModel.recordPersonalizedBeat(exId, beat)
                            },
                            onEvaluateSpontaneous = { exercise, reply ->
                                viewModel.evaluateSpontaneousExercise(exercise, reply)
                            },
                            onResetSpontaneousEval = {
                                viewModel.resetSpontaneousEval()
                            },
                            onRateSrsCard = { card, quality ->
                                viewModel.rateSrsCard(card, quality)
                            },
                            onRecordRepoStep = { uId, stepType ->
                                viewModel.recordRepoUnitStep(uId, stepType)
                            },
                            onRecordMediaMission = { missionId, ok ->
                                viewModel.recordMediaMissionCompleted(missionId, ok)
                            },
                            onSubmitQuizProbe = { item, selectedIndex, responseTimeMs, markCalibrated ->
                                viewModel.submitEmbeddedQuizProbe(
                                    item = item,
                                    selectedIndex = selectedIndex,
                                    responseTimeMs = responseTimeMs,
                                    markCalibrated = markCalibrated
                                )
                            },
                            onEvaluateSituationReply = { title, prompt, obj, reply, pillar ->
                                viewModel.evaluateSituationReply(title, prompt, obj, reply, pillar)
                            },
                            onEvaluateAdaptiveProduction = viewModel::evaluateAdaptiveProductionResponse,
                            onResetAdaptiveProductionEval = viewModel::resetAdaptiveProductionEval,
                            onResetSituationEval = {
                                viewModel.resetSituationEval()
                            },
                            onConcludeStint = { completedCount, sessionStartedAtMs, plannedDurationMinutes ->
                                viewModel.concludeStintAndAdapt(
                                    completedCount,
                                    sessionStartedAtMs,
                                    plannedDurationMinutes
                                )
                            },
                            onAdvanceStintCycle = {
                                viewModel.advanceStintCycle()
                            },
                            onOpenEngineSettings = {
                                navController.popBackStack()
                                openSubScreen(ROUTE_CONTROLLER)
                            },
                            onExitToHome = {
                                if (!navController.popBackStack(ROUTE_HUB, inclusive = false)) {
                                    navigateTop(ROUTE_HUB)
                                }
                            }
                        )
                    }

                    composable(ROUTE_OUTCOMES) {
                        LearningOutcomesScreen(
                            controlState = state,
                            recordings = speakingRecordings,
                            observations = learningObservations,
                            generatedContentVersions = generatedContentVersions,
                            recordingActionError = recordingActionError,
                            generatedContentActionError = generatedContentActionError,
                            onDeleteRecording = viewModel::deleteSpeakingRecording,
                            onRejectGeneratedContentVersion = viewModel::rejectGeneratedContentVersion,
                            onSaveBenchmark = { recordingId, transcript, promptId, raterId, fluency, pronunciation, interaction, notes ->
                                viewModel.recordHumanSpeakingBenchmark(
                                    recordingId = recordingId,
                                    transcript = transcript,
                                    promptId = promptId,
                                    raterId = raterId,
                                    fluency = fluency,
                                    pronunciation = pronunciation,
                                    interaction = interaction,
                                    notes = notes
                                )
                            },
                            onOpenProfile = { navigateTop(ROUTE_PROFILE) }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            selectedTheme = vibeTheme,
                            dailyGoalMinutes = state.dailyGoalMinutes,
                            selectedTrack = state.selectedContextTrack,
                            isAutoRotateTrack = state.isAutoRotateTrack,
                            selectedInterests = contentInterests,
                            learnerProfile = learnerProfile,
                            learnerDataDeletionError = learnerDataDeletionError,
                            pendingOfflineAssessmentCount = offlineAssessmentQueue.size,
                            offlineAssessmentQueueError = offlineAssessmentQueueError,
                            onSelectTheme = viewModel::selectVibeTheme,
                            onSelectGoal = viewModel::setDailyGoal,
                            onSelectTrack = viewModel::selectContextTrack,
                            onToggleInterest = viewModel::toggleContentInterest,
                            onSaveLearnerProfile = viewModel::saveLearnerProfile,
                            onRetryOfflineAssessments = viewModel::retryOfflineAssessments,
                            onDeleteAllLearnerData = viewModel::deleteAllLearnerData
                        )
                    }

                }
            }
        }
    }
}
