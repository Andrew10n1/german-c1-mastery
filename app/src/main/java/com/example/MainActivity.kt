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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.ArenaMode
import com.example.ui.MainViewModel
import com.example.ui.screens.AiC1StudioScreen
import com.example.ui.screens.ControllerCenterScreen
import com.example.ui.screens.DailySessionScreen
import com.example.ui.screens.DiagnosticArenaScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RepoUnitStudioScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.SessionPlayerScreen
import com.example.ui.screens.VisualLessonScreen
import com.example.ui.theme.DockDestinationSpec
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

const val ROUTE_HUB = "hub"
const val ROUTE_ROADMAP = "roadmap"
const val ROUTE_CONTROLLER = "controller"
const val ROUTE_SESSION = "session?startIndex={startIndex}"
const val ROUTE_ARENA = "arena"
const val ROUTE_AI_STUDIO = "ai_studio"
const val ROUTE_REPO_UNIT = "unit/{unitId}"
const val ROUTE_LESSON = "lesson/{moduleId}"

private val TopDestinations = listOf(
    DockDestinationSpec(
        route = ROUTE_HUB,
        label = "Daily Stint",
        selectedIcon = Icons.Filled.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        testTag = "nav_hub"
    ),
    DockDestinationSpec(
        route = ROUTE_ROADMAP,
        label = "Roadmap",
        selectedIcon = Icons.Filled.Route,
        unselectedIcon = Icons.Outlined.Route,
        testTag = "nav_roadmap"
    ),
    DockDestinationSpec(
        route = ROUTE_CONTROLLER,
        label = "Engine",
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_engine"
    )
)

private val TopLevelRouteSet = setOf(ROUTE_HUB, ROUTE_ROADMAP, ROUTE_CONTROLLER)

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
    val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
    val writingState by viewModel.writingState.collectAsStateWithLifecycle()
    val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
    val drillGenState by viewModel.drillGenState.collectAsStateWithLifecycle()
    val aiOrchestrationState by viewModel.aiOrchestrationState.collectAsStateWithLifecycle()
    val situationEvalState by viewModel.situationEvalState.collectAsStateWithLifecycle()
    val spontaneousEvalState by viewModel.spontaneousEvalState.collectAsStateWithLifecycle()
    val lastPruneCount by viewModel.lastPruneCount.collectAsStateWithLifecycle()
    val postSessionAdaptation by viewModel.postSessionAdaptation.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    var pendingAutoStartSession by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isFocusedSubScreen = currentRoute?.startsWith("lesson/") == true ||
        currentRoute?.startsWith("unit/") == true ||
        currentRoute?.startsWith("session") == true ||
        currentRoute == ROUTE_ARENA ||
        currentRoute == ROUTE_AI_STUDIO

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
                        destinations = TopDestinations,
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
                        TopDestinations.forEach { dest ->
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
                        DailySessionScreen(
                            controlState = state,
                            selectedVibeTheme = vibeTheme,
                            onSelectVibeTheme = { theme -> viewModel.selectVibeTheme(theme) },
                            onSelectContextTrack = { track -> viewModel.selectContextTrack(track) },
                            onStartSession = { startIndex ->
                                viewModel.prepareNewSession()
                                openSubScreen("session?startIndex=$startIndex")
                            },
                            onOpenRoadmap = {
                                navigateTop(ROUTE_ROADMAP)
                            },
                            onOpenEngineSettings = {
                                navigateTop(ROUTE_CONTROLLER)
                            },
                            onOpenAiStudio = {
                                openSubScreen(ROUTE_AI_STUDIO)
                            },
                            onOpenArena = {
                                openSubScreen(ROUTE_ARENA)
                            }
                        )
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
                            onRecordRepoStep = { uId, stepType, boost ->
                                viewModel.recordRepoUnitStep(uId, stepType, boost)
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
                            onResetSituationEval = {
                                viewModel.resetSituationEval()
                            },
                            onConcludeStint = { completedCount ->
                                viewModel.concludeStintAndAdapt(completedCount)
                            },
                            onAdvanceStintCycle = {
                                viewModel.advanceStintCycle()
                            },
                            onOpenEngineSettings = {
                                navController.popBackStack()
                                navigateTop(ROUTE_CONTROLLER)
                            },
                            onExitToHome = {
                                popOrGoHome()
                            }
                        )
                    }

                    composable(ROUTE_ROADMAP) {
                        RoadmapScreen(
                            controlState = state,
                            onOpenUnitStudio = { unitId ->
                                viewModel.resetSituationEval()
                                openSubScreen("unit/$unitId")
                            },
                            onStartUnitDrill = { pillar ->
                                viewModel.startArenaSession(
                                    mode = ArenaMode.PINNED_PILLAR,
                                    pinnedPillar = pillar
                                )
                                openSubScreen(ROUTE_ARENA)
                            },
                            onPinPillarToEngine = { pillar ->
                                val alreadyPinned = state.commanderConfig.commanderEnabled &&
                                    state.commanderConfig.pinnedFocusPillar == pillar
                                viewModel.pinFocusPillarInCommander(if (alreadyPinned) null else pillar)
                            },
                            onOpenCalibration = {
                                viewModel.startArenaSession(ArenaMode.CALIBRATION_SWEEP)
                                openSubScreen(ROUTE_ARENA)
                            },
                            onOpenAiStudio = { openSubScreen(ROUTE_AI_STUDIO) }
                        )
                    }

                    composable(ROUTE_CONTROLLER) {
                        ControllerCenterScreen(
                            controlState = state,
                            selectedVibeTheme = vibeTheme,
                            aiOrchestrationState = aiOrchestrationState,
                            lastPruneCount = lastPruneCount,
                            onSelectVibeTheme = { theme -> viewModel.selectVibeTheme(theme) },
                            onRunAiOptimizer = { viewModel.runAiCurriculumOptimizer() },
                            onRunParetoPruneSweep = { viewModel.runParetoPruneSweep() },
                            onRestorePrunedItem = { id -> viewModel.restorePrunedItem(id) },
                            onLaunchMistakeRepair = {
                                viewModel.prepareNewSession()
                                openSubScreen("session?startIndex=0")
                            },
                            onSelectStrategy = { mode -> viewModel.setStrategyMode(mode) },
                            onUpdateDailyGoal = { mins -> viewModel.setDailyGoal(mins) },
                            onSelectContextTrack = { track -> viewModel.selectContextTrack(track) },
                            onStartCalibration = {
                                viewModel.startArenaSession(ArenaMode.CALIBRATION_SWEEP)
                                openSubScreen(ROUTE_ARENA)
                            },
                            onJumpToPillarModule = { pillar ->
                                val targetUnit = state.prioritizedRepoUnits
                                    .firstOrNull { it.unit.mappedPillar == pillar }?.unit
                                if (targetUnit != null) {
                                    viewModel.resetSituationEval()
                                    openSubScreen("unit/${targetUnit.id}")
                                } else {
                                    val mod = state.orderedModules.firstOrNull { it.module.pillar == pillar }?.module
                                        ?: state.orderedModules.first().module
                                    openSubScreen("lesson/${mod.id}")
                                }
                            },
                            onOpenAiStudio = { openSubScreen(ROUTE_AI_STUDIO) },
                            onResetTelemetry = { viewModel.resetDiagnostics() },
                            onSetCommanderEnabled = { enabled -> viewModel.setCommanderEnabled(enabled) },
                            onPinFocusPillar = { pillar -> viewModel.pinFocusPillarInCommander(pillar) },
                            onToggleBeatType = { beatType -> viewModel.toggleBeatTypeInCommander(beatType) },
                            onSetAudioSpeed = { speed -> viewModel.setCommanderAudioSpeed(speed) },
                            onSetDifficultyOffset = { offset -> viewModel.setCommanderDifficultyOffset(offset) },
                            onResetCommanderAutopilot = { viewModel.resetCommanderToAutopilot() }
                        )
                    }

                    composable(
                        route = ROUTE_REPO_UNIT,
                        arguments = listOf(navArgument("unitId") { type = NavType.StringType })
                    ) { backStack ->
                        val unitId = backStack.arguments?.getString("unitId") ?: "s0-profile"
                        val repoUnit = viewModel.getRepoUnitById(unitId)
                        if (repoUnit != null) {
                            RepoUnitStudioScreen(
                                unit = repoUnit,
                                activeContextTrack = state.selectedContextTrack,
                                situationEvalState = situationEvalState,
                                onSelectContextTrack = { track -> viewModel.selectContextTrack(track) },
                                onStepCompleted = { uId, stepType, boost ->
                                    viewModel.recordRepoUnitStep(uId, stepType, boost)
                                },
                                onEvaluateSituationReply = { title, prompt, obj, reply, pillar ->
                                    viewModel.evaluateSituationReply(title, prompt, obj, reply, pillar)
                                },
                                onResetSituationEval = { viewModel.resetSituationEval() },
                                onLaunchPillarDrill = { pillar ->
                                    viewModel.startArenaSession(
                                        mode = ArenaMode.PINNED_PILLAR,
                                        pinnedPillar = pillar
                                    )
                                    navController.popBackStack()
                                    openSubScreen(ROUTE_ARENA)
                                },
                                onBack = { popOrGoHome() }
                            )
                        }
                    }

                    composable(
                        route = ROUTE_LESSON,
                        arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
                    ) { backStack ->
                        val moduleId = backStack.arguments?.getString("moduleId")
                        val module = moduleId?.let { viewModel.getModuleById(it) }
                            ?: state.orderedModules.first().module
                        VisualLessonScreen(
                            module = module,
                            onSlideViewed = { pillar, idx, cpCorrect ->
                                viewModel.recordSlideSeen(pillar, idx, cpCorrect)
                            },
                            onLaunchPillarDrill = { pillar ->
                                viewModel.startArenaSession(
                                    mode = ArenaMode.PINNED_PILLAR,
                                    pinnedPillar = pillar
                                )
                                navController.popBackStack()
                                openSubScreen(ROUTE_ARENA)
                            },
                            onBack = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_ARENA) {
                        DiagnosticArenaScreen(
                            controlState = state,
                            arenaState = arenaState,
                            onStartSession = { mode -> viewModel.startArenaSession(mode) },
                            onSelectOption = { idx -> viewModel.selectArenaOption(idx) },
                            onSubmitAnswer = { viewModel.submitArenaAnswer() },
                            onDismissIntervention = { viewModel.dismissIntervention() },
                            onAdvanceQuestion = { viewModel.advanceArenaQuestion() },
                            onOpenAiForge = { openSubScreen(ROUTE_AI_STUDIO) },
                            onBack = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_AI_STUDIO) {
                        AiC1StudioScreen(
                            controlState = state,
                            writingState = writingState,
                            tutorState = tutorState,
                            drillGenState = drillGenState,
                            onEvaluateWriting = { draft, topic -> viewModel.evaluateWriting(draft, topic) },
                            onGenerateDrills = { pillar -> viewModel.generateAdaptiveAiDrills(pillar) },
                            onLaunchGeneratedDrills = { items ->
                                viewModel.startArenaSession(
                                    mode = ArenaMode.AI_CUSTOM_DRILLS,
                                    customAiItems = items
                                )
                                openSubScreen(ROUTE_ARENA)
                            },
                            onAskCoach = { q -> viewModel.askSocraticCoach(q) },
                            onBack = { popOrGoHome() }
                        )
                    }
                }
            }
        }
    }
}
