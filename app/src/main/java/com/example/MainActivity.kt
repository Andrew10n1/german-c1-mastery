package com.example

import android.content.Intent
import android.os.Bundle
import androidx.core.content.edit
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.ds.DsSpace
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.settings.errorJournalDataStore
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.resource.ConnectivityMonitor
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.GeminiApiKeyStore
import com.example.ui.ArticleReaderUiState
import com.example.ui.MainViewModel
import com.example.ui.journalCorrectForm
import com.example.ui.journalMistake
import com.example.ui.AdaptiveProductionPreparationState
import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.toProficiencyProfile
import com.example.domain.engine.mistakeCategory
import com.example.ui.screens.SpeakHomeScreen
import com.example.ui.screens.ExamSimulationScreen
import com.example.ui.screens.RoadmapPathScreen
import com.example.ui.screens.CoachHomeScreen
import com.example.ui.screens.ExploreOpenRoute
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ReadingLibraryScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.SonareWelcomeScreen
import com.example.ui.screens.BibliothekScreen
import com.example.ui.screens.exploreOpenRoute
import com.example.ui.components.WordMeaningSheet
import com.example.ui.screens.FortschrittScreen
import com.example.legal.LegalDocumentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.ds.DsBackAction
import com.example.ui.screens.SessionPlayerScreen
import com.example.ui.theme.FloatingDockNavigationBar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // Bug-scan fix E-P1-3 (29 Nov 2026): reminder deep links arrive via
    // onNewIntent when the activity is already alive (singleTop); without
    // this the open_destination extra was read only in onCreate and dropped.
    private val pendingOpenDestination = MutableStateFlow<String?>(null)

    // 8 Dec 2026: text or a link shared from another app (alias ShareToMeineQuellen). Held here until the
    // Meine Quellen screen has pre-filled its input; nothing is added to the list without a tap.
    private val pendingSharedText = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenDestination.value = intent.getStringExtra(EXTRA_OPEN_DESTINATION)
        ShareIntent.sharedInput(intent)?.let { pendingSharedText.value = it }
    }

    override fun onStop() {
        super.onStop()
        // Bug sweep 12 Dec 2026: a bundled practice clip must not keep playing once the app is in the background.
        com.example.ui.screens.AssetAudioPlayback.pauseActive()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        GeminiApiKeyStore.initialize(this)
        com.example.ui.sound.FocusStageSoundManager.init(this)

        enableEdgeToEdge()

        // Item 11: read the reminder deep-link extra outside composition, once,
        // so the start destination is fixed from the launch intent.
        val openDestinationExtra = intent?.getStringExtra(EXTRA_OPEN_DESTINATION)
        if (savedInstanceState == null) pendingOpenDestination.value = openDestinationExtra
        // A recreated activity (process death) must not replay the same share.
        if (savedInstanceState == null) ShareIntent.sharedInput(intent)?.let { pendingSharedText.value = it }

        setContent {
            val rootViewModel: MainViewModel = viewModel()
            // Dark-only design: system light mode never inverts the app identity.
            GermanC1Theme {
                val basePalette = LocalVibePalette.current
                // Item 24: system bars take the canvas colour so they never
                // flash a foreign surface over the stage.
                val canvasColor = basePalette.canvasBg
                androidx.compose.runtime.LaunchedEffect(canvasColor) {
                    window.statusBarColor = canvasColor.toArgb()
                    window.navigationBarColor = canvasColor.toArgb()
                }
                // App-wide text size (3 Dec 2026, Instinct): scales sp text on top of the system
                // font scale; 1.0 = unchanged. Set in Profil, stored in the content datastore.
                val appTextScale by rootViewModel.appTextScale.collectAsStateWithLifecycle()
                val baseDensity = androidx.compose.ui.platform.LocalDensity.current
                val scaledDensity = remember(baseDensity, appTextScale) {
                    androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * appTextScale)
                }
                CompositionLocalProvider(
                    LocalVibePalette provides basePalette,
                    androidx.compose.ui.platform.LocalDensity provides scaledDensity
                ) {
                    GermanC1AppRoot(
                        viewModel = rootViewModel,
                        openDestination = openDestinationExtra,
                        pendingOpenDestination = pendingOpenDestination,
                        onPendingDestinationConsumed = { pendingOpenDestination.value = null },
                        pendingSharedText = pendingSharedText,
                        onSharedTextConsumed = { pendingSharedText.value = null }
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun GermanC1AppRoot(
    viewModel: MainViewModel = viewModel(),
    openDestination: String? = null,
    pendingOpenDestination: StateFlow<String?> = MutableStateFlow(null),
    onPendingDestinationConsumed: () -> Unit = {},
    pendingSharedText: StateFlow<String?> = MutableStateFlow(null),
    onSharedTextConsumed: () -> Unit = {}
) {
    val controlState by viewModel.controlState.collectAsStateWithLifecycle()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val adaptiveProductionPreparation by viewModel.adaptiveProductionPreparation.collectAsStateWithLifecycle()

    // Sonare's welcome is a single, skippable introduction, not a setup wizard.
    // Reminder deep links go straight to their destination and count as entry.
    val appContext = LocalContext.current.applicationContext
    val welcomePreferences = remember(appContext) {
        appContext.getSharedPreferences("sonare_first_run", android.content.Context.MODE_PRIVATE)
    }
    var hasCompletedWelcome by remember(appContext, openDestination) {
        mutableStateOf(
            openDestination != null ||
                welcomePreferences.getBoolean("welcome_completed", false)
        )
    }
    // 3 Dec 2026 (lane I): Dein Deutsch runs once, right after the welcome, for new installs only.
    // Anyone who already completed the welcome (existing installs) or arrived by a deep link skips it.
    var personalisationDone by remember(appContext, openDestination) {
        mutableStateOf(
            openDestination != null ||
                welcomePreferences.getBoolean("personalisation_done", false) ||
                welcomePreferences.getBoolean("welcome_completed", false)
        )
    }
    LaunchedEffect(openDestination) {
        if (openDestination != null && !welcomePreferences.getBoolean("welcome_completed", false)) {
            welcomePreferences.edit { putBoolean("welcome_completed", true) }
        }
    }

    val state = controlState
    if (state == null) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
            com.example.ui.screens.AppStartupSkeleton(
                modifier = Modifier.padding(innerPadding),
                onRetry = viewModel::retryStartup
            )
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val articleReaderState by viewModel.articleReaderState.collectAsStateWithLifecycle()
    val room = when {
        !hasCompletedWelcome -> com.example.ui.screens.EditorialCityRoom.FIRST_DOOR
        !personalisationDone -> com.example.ui.screens.EditorialCityRoom.FIRST_LENS
        articleReaderState !is ArticleReaderUiState.Idle &&
            currentRoute in setOf(ROUTE_EXPLORE, ROUTE_BIBLIOTHEK, ROUTE_LESESAAL) -> com.example.ui.screens.EditorialCityRoom.READING_ROOM
        else -> editorialCityRoom(currentRoute)
    }
    // Keep the camera alive across the welcome, the optional lens, and the ordinary navigation graph.
    com.example.ui.screens.EditorialCityCameraHost(room, ordinaryWindow = currentRoute in editorialRoomToolEntries) {
    if (!hasCompletedWelcome) {
        SonareWelcomeScreen(
            onStart = {
                welcomePreferences.edit { putBoolean("welcome_completed", true) }
                hasCompletedWelcome = true
            },
            // 7 Dec 2026 (UX slice B8): the optional goal card persists through the same path the Profil goal knob uses.
            onGoalChosen = viewModel::setDailyGoal
        )
        // 8 Dec 2026: reinstall with an auto snapshot restored by Android's backup: offer restore or fresh start.
        com.example.ui.screens.AutoRestorePrompt(viewModel.backup)
        return@EditorialCityCameraHost
    }

    if (!personalisationDone) {
        val finishPersonalisation = {
            welcomePreferences.edit { putBoolean("personalisation_done", true) }
            personalisationDone = true
        }
        com.example.ui.screens.PersonalisationRoute(
            viewModel = viewModel,
            onFinish = finishPersonalisation,
            onSkip = finishPersonalisation
        )
        return@EditorialCityCameraHost
    }

    // Bug-scan fix E-P1-3 (29 Nov 2026): a reminder tap while the app is
    // already running delivers a new intent to the live activity; route its
    // open_destination into the NavController instead of dropping it.
    val pendingDestination by pendingOpenDestination.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDestination, currentRoute) {
        if (currentRoute == null) return@LaunchedEffect
        if (pendingDestination == DEST_REVIEWS) {
            // Cold and warm reminders open actual reviews, with Heute underneath.
            navController.navigate(ROUTE_FLASHCARDS) {
                popUpTo(ROUTE_HUB)
                launchSingleTop = true
            }
        }
        // Consume every handoff, also an unknown destination, so it cannot stick.
        if (pendingDestination != null) onPendingDestinationConsumed()
    }
    // Bug-scan fix E-P2-2 (29 Nov 2026): exam, paywall and debrief are focus
    // screens too — the dock must not stay visible (and navigable) mid-exam
    // or mid-purchase.
    // One-shot handoff when a saved source is opened from Bibliothek.
    // One-shot: YouTube channel to open on the Podcasts/Video screen (Easy German etc.).
    var pendingYouTubeChannel by remember { mutableStateOf<String?>(null) }
    var pendingExploreResource by remember {
        mutableStateOf<com.example.data.resource.GermanLearningResource?>(null)
    }
    // (§10 nav vanishes inside experiences, 29 Nov 2026.) The article
    // reader is not a route either — it is an overlay rendered from
    // viewModel.articleReaderState in the Explore and session composables
    // below — so its state is hoisted here: any non-Idle state (Loading /
    // Ready / Failed) means the reading experience owns the screen. The
    // local collections in those two composables read this hoisted value.
    // 30 Nov 2026: focus flows own the viewport. The dock (or rail on
    // wide layouts) is hidden during immersive reading, listening, speaking,
    // writing, sessions, exams, placement, story, debrief and paywall flows.
    // The Article Reader is an overlay rather than a route, so its state must
    // be included explicitly to prevent the dock from drawing over the reader.
    // Immersive reading, listening and practice routes own the viewport.
    // The dock must never overlay their controls or content. The article reader
    // is an overlay rather than a route, so its state also participates here.
    val isFocusedSubScreen = shouldHidePrimaryNavigation(
        route = currentRoute,
        articleReaderActive = articleReaderState !is ArticleReaderUiState.Idle
    )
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
        // Keep sub-screen navigation shallow: moving from one menu to another
        // replaces the current branch instead of stacking menus indefinitely.
        val parentRoute = dockRouteFor(currentRoute) ?: ROUTE_HUB
        navController.navigate(route) {
            if (currentRoute != parentRoute) {
                popUpTo(parentRoute) { saveState = true }
            }
            launchSingleTop = true
            restoreState = routeRestoresState(route)
        }
    }

    // A detail in the same room restores its originating tab, field, or open settings on Back.
    fun openRoomDetail(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    // Shared text from another app: open Meine Quellen; the screen takes the text and calls onSharedTextConsumed.
    val sharedText by pendingSharedText.collectAsStateWithLifecycle()
    LaunchedEffect(sharedText, currentRoute) {
        if (sharedText != null && currentRoute != null && currentRoute != ROUTE_MEINE_QUELLEN) {
            if (currentRoute != ROUTE_EXPLORE) navigateTop(ROUTE_EXPLORE)
            navController.navigate(ROUTE_MEINE_QUELLEN) { launchSingleTop = true }
        }
    }

    /**
     * Selecting the already-active dock destination from one of its child
     * routes returns to that destination's root. Do not route through
     * navigateTop here: save/restore can resurrect the child route and make
     * the selected tab appear not to respond.
     */
    fun selectDockDestination(route: String) {
        if (currentRoute == route) return
        if (shouldReturnToDockRoot(currentRoute, route)) {
            if (navController.popBackStack(route, inclusive = false)) return
        }
        navigateTop(route)
    }

    fun popOrGoHome() {
        if (!navController.popBackStack()) {
            navigateTop(ROUTE_HUB)
        }
    }

    val routeReveal = com.example.ui.ds.LocalSonareReveal.current
    val palette = LocalVibePalette.current
    // Redesign directive §5.3: route transitions collapse to instant state
    // changes under reduced motion. Read once per function from the
    // CompositionLocal provided at the theme root (Theme.kt:120); do not
    // re-create the state here — the theme root is the single provider.
    val topDestinations = remember(palette.iconSet, state.dueSrsCount) {
        val base = topDestinationsFor(palette.iconSet)
        // Daily-return signal: the hub carries a quiet badge while reviews are due.
        if (state.dueSrsCount > 0) {
            base.map { if (it.route == ROUTE_HUB) it.copy(badge = true) else it }
        } else {
            base
        }
    }
    // §37: non-blocking global offline banner.
    val online by remember(appContext) { ConnectivityMonitor.onlineFlow(appContext) }
        .collectAsStateWithLifecycle(initialValue = ConnectivityMonitor.isOnline(appContext))
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.userMessages.collect { message -> snackbarHostState.showSnackbar(message) }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = palette.canvasBg,
            bottomBar = {
                if (!useNavigationRail && !isFocusedSubScreen) {
                    FloatingDockNavigationBar(
                        destinations = topDestinations,
                        currentRoute = dockRouteFor(currentRoute),
                        onSelect = { route -> selectDockDestination(route) }
                    )
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Silent-failure fix (25 Nov): recording actions reported errors only
            // into a StateFlow no screen read; surface them as a transient banner.
            val recordingActionError by viewModel.recordingActionError.collectAsStateWithLifecycle()
            recordingActionError?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.warningRed.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md, vertical = DsSpace.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.warningRed,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.warningRed,
                            modifier = Modifier.clickable { viewModel.dismissRecordingActionError() }
                        )
                    }
                }
            }
            if (!online) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = androidx.compose.ui.graphics.Color(0xFF161C33)
                ) {
                    Text(
                        text = "Offline – gespeicherte Inhalte bleiben verfügbar; KI-Funktionen brauchen Verbindung.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxSize().weight(1f)) {
                if (useNavigationRail && !isFocusedSubScreen) {
                    NavigationRail(
                        containerColor = palette.dockSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        val selectedFg = contentColorOnAccent(palette.primaryAccent)
                        topDestinations.forEach { dest ->
                            val selected = dockRouteFor(currentRoute) == dest.route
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
                                    Box {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = null // the visible label below already names the item
                                        )
                                        if (dest.badge) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.goldAccent)
                                            )
                                        }
                                    }
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                com.example.ui.ds.FocusMorphHost(Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    // Item 11: a reminder tap deep-links into the due reviews
                    // (Üben) instead of dropping the learner at the app root.
                    startDestination = ROUTE_HUB,
                    // Route motion is the camera's handoff, never extra travel on pinned companion controls.
                    enterTransition = {
                        sonareRouteEnter(initialState.destination.route, targetState.destination.route, pop = false,
                            animate = routeReveal && !com.example.ui.theme.renderAnimationsStatic)
                    },
                    exitTransition = {
                        sonareRouteExit(initialState.destination.route, targetState.destination.route, pop = false,
                            animate = routeReveal && !com.example.ui.theme.renderAnimationsStatic)
                    },
                    popEnterTransition = {
                        sonareRouteEnter(initialState.destination.route, targetState.destination.route, pop = true,
                            animate = routeReveal && !com.example.ui.theme.renderAnimationsStatic)
                    },
                    popExitTransition = {
                        sonareRouteExit(initialState.destination.route, targetState.destination.route, pop = true,
                            animate = routeReveal && !com.example.ui.theme.renderAnimationsStatic)
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_HUB) {
                        val learningObservations by viewModel.learningObservations.collectAsStateWithLifecycle()
                        val storyArcStates by viewModel.storyArcStates.collectAsStateWithLifecycle()
                        val heuteDailyActivity by viewModel.dailyActivity.collectAsStateWithLifecycle()
                        val heuteSessionLength by viewModel.sessionLength.collectAsStateWithLifecycle()
                        val heuteSessionLengthNote by viewModel.sessionLengthNote.collectAsStateWithLifecycle()
                        val progress by viewModel.sessionProgress.collectAsStateWithLifecycle()
                        val restore = viewModel.sessionRestorePlan(state.dailySessionQueue, heuteSessionLength, progress)
                        // Master spec §41: no mandatory first-run wizard or placement
                        // barrier. Start at Heute; personalization progresses from learner
                        // evidence and remains available through the app.
                        val personalisation by viewModel.personalisationProfile.collectAsStateWithLifecycle()
                        CoachHomeScreen(
                            personalisationMix = personalisation.mixLabel(),
                            controlState = state,
                            openSubScreen = { route -> openSubScreen(route) },
                            learningObservations = learningObservations,
                            isAdaptiveTaskPreparing = isPreparingAdaptiveTask,
                            adaptiveTaskPreparationError = adaptiveTaskPreparationError,
                            onResumeSession = { openSubScreen("session?startIndex=0") },
                            onStartSession = { minutes ->
                                viewModel.startSessionWithDuration(minutes) {
                                    openSubScreen("session?startIndex=0")
                                }
                            },
                            onOpenProfile = { openSubScreen(ROUTE_PROFILE) },
                            storyArcs = storyArcStates,
                            dailyActivity = heuteDailyActivity,
                            completedBeatIds = restore.completedBeatIds,
                            skippedBeatIds = restore.skippedBeatIds,
                            sessionLength = heuteSessionLength,
                            sessionLengthNote = heuteSessionLengthNote,
                            onSelectSessionLength = viewModel::setSessionLength,
                            hoerbuchDaysSince = com.example.ui.screens.hoerbuchDaysSinceOpened(appContext)
                        )
                    }

                    composable(ROUTE_EXPLORE) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        // articleReaderState is hoisted above (dock decision) — reused here.
                        val exploreUiState by viewModel.exploreState.collectAsStateWithLifecycle()
                        val contentInterests by viewModel.effectiveInterests.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { viewModel.ensureExploreImages() }
                        val exploreLevels by viewModel.exploreLevels.collectAsStateWithLifecycle()
                        // Re-read the local article cache when the item set changes or an article finished loading (which caches its body).
                        LaunchedEffect(exploreUiState.report?.resources?.size, exploreUiState.savedResources.size, articleReaderState is com.example.ui.ArticleReaderUiState.Ready) {
                            viewModel.refreshExploreLevels()
                        }
                        // Own counters from the article exercises; re-read each time the Entdecken destination is entered.
                        val levelCalibration = remember { com.example.ui.screens.LevelCalibrationStore.load(appContext) }
                        val fieldProfile by viewModel.personalisationProfile.collectAsStateWithLifecycle()
                        val fieldTrack = com.example.domain.model.ContextTrack.fromId(
                            fieldProfile.fieldFor(0)?.contextTrackIds?.firstOrNull()
                        )
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.example.ui.screens.LocalFieldContextTrack provides fieldTrack,
                            com.example.ui.screens.LocalExploreLevels provides exploreLevels,
                            com.example.ui.screens.LocalLevelCalibration provides levelCalibration,
                            com.example.ui.ds.LocalNavAnimatedVisibilityScope provides this
                        ) {
                        ExploreScreen(
                            state = exploreUiState,
                            interestTopics = contentInterests,
                            onRefresh = viewModel::refreshExploreResources,
                            resourceToOpen = pendingExploreResource,
                            onResourceOpenConsumed = { pendingExploreResource = null },
                            onOpenYouTubeChannel = { id -> pendingYouTubeChannel = id; openSubScreen(ROUTE_VIDEO_CATALOGUE) },
                            onOpenCatalogue = { route -> openSubScreen(route) },
                            onToggleSave = viewModel::toggleSaveResource,
                            isSaved = viewModel::isResourceSaved,
                            onToggleCompleted = viewModel::toggleResourceCompleted,
                            articleReaderState = articleReaderState,
                            wordLookupState = wordLookupState,
                            onOpenArticle = viewModel::openNativeArticle,
                            onDismissArticle = viewModel::dismissArticleReader,
                            onWordTapped = viewModel::lookupTappedWord,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            sentenceTranslationState = sentenceTranslationState,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord
                        )
                        }
                    }

                    composable(ROUTE_LESESAAL) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        ReadingLibraryScreen(
                            wordLookupState = wordLookupState,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onWordTapped = { word, sentence, sourceTitle, sourceUrl ->
                                viewModel.lookupTappedWord(
                                    word = word,
                                    sentence = sentence,
                                    sourceTitle = sourceTitle,
                                    sourceUrl = sourceUrl
                                )
                            },
                            savedWordLemmas = savedWords.map { it.word.lemma },
                            // Authentic unit anchors open in the native reader
                            // overlay rendered just below this route.
                            onOpenAnchor = { resourceId -> viewModel.openLessonArticle(resourceId) },
                            onBack = { popOrGoHome() },
                        )
                        com.example.ui.screens.ArticleReaderOverlay(
                            state = articleReaderState,
                            wordLookupState = wordLookupState,
                            onWordTapped = viewModel::lookupTappedWord,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onClose = viewModel::dismissArticleReader,
                            onOpenOriginal = { url -> uriHandler.openUri(url) }
                        )
                    }
                    composable(ROUTE_LESEN_UEBUNG) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        ReadingLibraryScreen(
                            wordLookupState = wordLookupState,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onWordTapped = { word, sentence, sourceTitle, sourceUrl ->
                                viewModel.lookupTappedWord(
                                    word = word,
                                    sentence = sentence,
                                    sourceTitle = sourceTitle,
                                    sourceUrl = sourceUrl
                                )
                            },
                            savedWordLemmas = savedWords.map { it.word.lemma },
                            practiceOnly = true,
                            onBack = { popOrGoHome() },
                        )
                    }

                    // Four-destination shell (30 Nov 2026): Studio is the
                    // practice surface — four skill stages, one action each.
                    composable(ROUTE_STUDIO) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val passage = remember(context) {
                            com.example.data.curriculum.C1CurriculumRepository
                                .getInstance(context)
                                .getReadingPassages()
                                .firstOrNull()
                        }
                        StudioScreen(
                            dueReviews = controlState?.reviewDueSrsCount ?: 0,
                            savedWords = controlState?.savedVocabularyWords?.size ?: 0,
                            readingPassageTitle = passage?.title,
                            readingPassageWordCount = passage?.wordCount,
                            onStartSpeaking = { openSubScreen(ROUTE_SPEAK) },
                            onStartListening = { openSubScreen(ROUTE_LISTENING) },
                            onStartReading = { openSubScreen(ROUTE_LESEN_UEBUNG) },
                            onStartWriting = { openSubScreen(ROUTE_WRITING) },
                            onStartFlashcards = { openSubScreen(ROUTE_FLASHCARDS) },
                            // Due cards open the Vokabelkarten route; Lehrwerk below keeps the Üben hub (UX audit P1-5).
                            onReviewDue = { openSubScreen(ROUTE_FLASHCARDS) },
                            onOpenExam = { openSubScreen(ROUTE_EXAM) },
                            onOpenCurriculum = { openSubScreen(ROUTE_UBEN) },
                            onOpenCoach = { openSubScreen(ROUTE_COACH) },
                            onOpenProfile = { openSubScreen(ROUTE_PROFILE) },
                            onOpenFortschritt = { openSubScreen(ROUTE_FORTSCHRITT) },
                            onOpenAussprache = { openSubScreen(ROUTE_AUSSPRACHE) },
                            onOpenNachsprechen = { openSubScreen(ROUTE_NACHSPRECHEN) },
                            onOpenRetell = { openSubScreen(ROUTE_STUDIO_RETELL) },
                            onOpenAlltagsdeutsch = { openSubScreen(ROUTE_ALLTAGSDEUTSCH) },
                            onOpenSchreiben = { openSubScreen(ROUTE_SCHREIBEN_AUFGABEN) }
                        )
                    }

                    // Four-destination shell (30 Nov 2026): the personal
                    // library — saved words with their sentence, saved sources,
                    // and the reading room. Reads the Room-backed repositories.
                    composable(ROUTE_BIBLIOTHEK) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        val exploreUiState by viewModel.exploreState.collectAsStateWithLifecycle()
                        // Library was permanently empty on fresh installs: its starter
                        // shelf depends on Explore discovery, but entering Library never
                        // triggered that discovery. Fetch once on entry, then let the
                        // StateFlow update this screen. Saved bookmarks remain local.
                        LaunchedEffect(Unit) {
                            if (exploreUiState.report == null && !exploreUiState.isLoading) {
                                viewModel.refreshExploreResources()
                            }
                        }
                        LaunchedEffect(Unit) { viewModel.ensureExploreImages() }
                        BibliothekScreen(
                            savedWords = savedWords,
                            savedResources = exploreUiState.savedResources,
                            starterResources = if (exploreUiState.savedResources.isEmpty()) {
                                // Keep recommendations distinct from sources the learner actually saved.
                                exploreUiState.report?.resources.orEmpty().take(6)
                            } else {
                                emptyList()
                            },
                            dueReviewCount = controlState?.reviewDueSrsCount ?: 0,
                            onOpenWord = { word, sentence, sourceTitle, sourceUrl ->
                                // Preserve the origin metadata from saved vocabulary. It is
                                // needed by the lookup repository to reconnect a word to
                                // the article and context where it was collected.
                                viewModel.lookupTappedWord(
                                    word = word,
                                    sentence = sentence.orEmpty(),
                                    sourceTitle = sourceTitle.orEmpty(),
                                    sourceUrl = sourceUrl
                                )
                            },
                            onReviewWords = { openSubScreen(ROUTE_FLASHCARDS) }, // Karten üben (3 Dec 2026, Instinct): was the Üben hub
                            onOpenResource = { resource ->
                                if (exploreOpenRoute(resource) == ExploreOpenRoute.READER) {
                                    viewModel.openNativeArticle(resource)
                                } else {
                                    pendingExploreResource = resource
                                    navigateTop(ROUTE_EXPLORE)
                                }
                            },
                            onOpenReadingRoom = { navigateTop(ROUTE_EXPLORE) },
                            onExploreMore = { navigateTop(ROUTE_EXPLORE) },
                            onOpenWordSource = { wordSentence, sourceTitle, sourceUrl ->
                                // Return the learner to the exact source context a word was
                                // collected from. Prefer the live resource when the URL still
                                // matches one (it carries format, feed id and playback routing);
                                // otherwise rebuild a minimal article resource from the saved
                                // metadata so old words stay openable after feeds rotate.
                                val live = (exploreUiState.report?.resources.orEmpty() + exploreUiState.savedResources)
                                    .firstOrNull { it.url == sourceUrl }
                                if (live != null) {
                                    if (exploreOpenRoute(live) == ExploreOpenRoute.READER) {
                                        viewModel.openNativeArticle(live, highlightSentence = wordSentence)
                                    } else {
                                        pendingExploreResource = live
                                        navigateTop(ROUTE_EXPLORE)
                                    }
                                } else {
                                    viewModel.openNativeArticle(
                                        GermanLearningResource(
                                            id = "library-source-" + sourceUrl.hashCode(),
                                            title = sourceTitle.ifBlank { sourceUrl },
                                            sourceName = sourceTitle.ifBlank { "Bibliothek" },
                                            url = sourceUrl,
                                            format = GermanResourceFormat.ARTICLE,
                                            summaryDe = "",
                                            publishedAt = null,
                                            relatedSkills = emptySet(),
                                            accessNoteDe = ""
                                        ),
                                        highlightSentence = wordSentence
                                    )
                                }
                            },
                            onRetry = viewModel::refreshExploreResources,
                            isLoading = exploreUiState.isLoading,
                            errorMessage = exploreUiState.error.takeIf { exploreUiState.report == null }
                        )
                        WordMeaningSheet(
                            state = wordLookupState,
                            onSave = viewModel::saveTappedWord,
                            onDismiss = viewModel::dismissWordLookup,
                            sentenceTranslationState = sentenceTranslationState,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord
                        )
                        com.example.ui.screens.ArticleReaderOverlay(
                            state = articleReaderState,
                            wordLookupState = wordLookupState,
                            onWordTapped = viewModel::lookupTappedWord,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            sentenceTranslationState = sentenceTranslationState,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord,
                            onClose = viewModel::dismissArticleReader,
                            onOpenOriginal = { url -> uriHandler.openUri(url) },
                            onExerciseAnswered = { ex, picked, ok ->
                                if (ok) viewModel.journalCorrectForm(ex.answer)
                                else viewModel.journalMistake(
                                    ex.mistakeCategory,
                                    com.example.domain.errorjournal.MistakeSkill.READING, picked, ex.answer, ex.sentence
                                )
                            },
                            onOpenSourceStory = { resourceId ->
                                navController.navigate("story/source/${android.net.Uri.encode(resourceId)}")
                            }
                        )
                    }

                    // §47.1/§47.6: Üben practice hub — primary destination.
                    composable(ROUTE_UBEN) {
                        com.example.ui.screens.UebenHubScreen(
                            onGrammar = { openSubScreen(ROUTE_ROADMAP) },
                            onStartDrill = { openSubScreen(ROUTE_AI_TRAINING) },
                            onBack = { popOrGoHome() },
                            modules = remember { com.example.data.curriculum.C1CurriculumRepository.getInstance(appContext).getAllModules() },
                            quizPool = remember { com.example.data.curriculum.C1CurriculumRepository.getInstance(appContext).getAllQuizItems() },
                            onQuizAnswer = { item, index -> viewModel.submitEmbeddedQuizProbe(item, index, 1_500L) },
                            onCheckpointAnswer = { pillar, slideIndex, correct -> viewModel.recordSlideSeen(pillar, slideIndex, correct) },
                            onTaggedCheckpointAnswer = { pillar, slideIndex, correct, skill -> viewModel.recordSlideSeen(pillar, slideIndex, correct, skill) }
                        )
                    }

                    // GAP-2 option C (29 Nov 2026): dedicated listening route —
                    // the hub tile promises "Szenen und Podcasts"; it now opens
                    // the listening immersion instead of the generic session.
                    composable(ROUTE_LISTENING) {
                        com.example.ui.screens.ListeningRouteScreen(
                            onBack = { popOrGoHome() },
                            onWordTapped = viewModel::lookupTappedWord,
                            onRecordMediaMission = { missionId, ok ->
                                viewModel.recordMediaMissionCompleted(missionId, ok)
                            },
                            savedVocabularyWords = controlState?.savedVocabularyWords.orEmpty(),
                            onListeningFreeResponse = { missionId, mode, text ->
                                viewModel.recordListeningFreeResponse(missionId, mode, text)
                            }
                        )
                    }

                    composable(ROUTE_FLASHCARDS) {
                        val vocabTranslation by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        com.example.ui.screens.FlashcardScreen(
                            onBack = { popOrGoHome() },
                            onRateCard = { card, quality -> viewModel.rateSrsCard(card, quality) },
                            translation = vocabTranslation,
                            onTranslateSentence = viewModel::translateSentence,
                            onEnroll = viewModel::enrollVocabulary
                        )
                    }

                    // GAP-2 option C (29 Nov 2026): dedicated writing route —
                    // the hub tile promises "Entwurf und Korrektur"; it now opens
                    // the writing studio instead of the generic session.
                    composable(ROUTE_WRITING) {
                        val writingEvalState by viewModel.writingState.collectAsStateWithLifecycle()
                        val adaptiveProductionEval by viewModel.adaptiveProductionEval.collectAsStateWithLifecycle()
                        com.example.ui.screens.WritingRouteScreen(
                            evalState = adaptiveProductionEval,
                            writingEvalState = writingEvalState,
                            onEvaluate = viewModel::evaluateAdaptiveProductionResponse,
                            onReset = viewModel::resetAdaptiveProductionEval,
                            onEvaluateWriting = { text, topic, isRevision, previous ->
                                viewModel.evaluateWriting(text, topic, isRevision, previous)
                            },
                            onRetryWriting = { topic ->
                                viewModel.retryLastWritingEvaluation(topic ?: "")
                            },
                            onSaveWritingSubmission = viewModel::saveWritingSubmission,
                            onResetWritingEval = viewModel::resetWritingEval,
                            onBack = { popOrGoHome() }
                        )
                    }

                    // §47.1/§47.7: Coach adaptive intelligence center — primary destination.
                    composable(ROUTE_COACH) {
                        val skillEvidence = controlState?.skillEvidence.orEmpty()
                        val decisionFeed = controlState?.decisionFeed.orEmpty()
                        val adaptation by viewModel.postSessionAdaptation.collectAsStateWithLifecycle()
                        // Lane 4 (29 Nov 2026): Coach keeps the debrief button after a
                        // new session starts (postSessionAdaptation is cleared then).
                        val lastDebrief by viewModel.lastCoachDebrief.collectAsStateWithLifecycle()
                        val priority = controlState?.remediationPlan?.objectiveDe.orEmpty()
                        val completedUnitIds = controlState?.prioritizedRepoUnits
                            ?.filter { it.completedStepsCount >= 4 }
                            ?.map { it.unit.id }?.toSet().orEmpty()
                        val dailyActivityForForecast by viewModel.dailyActivity.collectAsStateWithLifecycle()
                        val finishEstimate = com.example.domain.engine.FinishDateEstimator.estimate(
                            units = controlState?.prioritizedRepoUnits.orEmpty(),
                            activeEpochDays = dailyActivityForForecast.filter { it.activityCount > 0 }.map { it.epochDay },
                            nowMillis = System.currentTimeMillis()
                        )
                        com.example.ui.screens.CoachHubScreen(
                            skillEvidence = skillEvidence,
                            learnerEvidenceReport = controlState?.learnerEvidenceReport,
                            contentLibrarySummary = controlState?.contentLibrarySummary,
                            decisionFeed = decisionFeed,
                            adaptation = adaptation,
                            lastCoachDebrief = lastDebrief,
                            currentPriorityDe = priority,
                            onOpenDebrief = { navController.navigate(ROUTE_DEBRIEF) { launchSingleTop = true } },
                            onOpenProgress = { openSubScreen(ROUTE_FORTSCHRITT) },
                            onTalkToCoach = { openSubScreen(ROUTE_SPEAK) },
                            onBack = { popOrGoHome() },
                            completedUnitIds = completedUnitIds,
                            finishDateEstimate = finishEstimate,
                            onStartMiniPathDay = { day ->
                                if (day.isRoleplay) openRoomDetail(storyRoute(day.contentId))
                                else openSubScreen(ROUTE_ROADMAP)
                            },
                            onOpenAiTraining = { openRoomDetail(ROUTE_AI_TRAINING) },
                            onOpenPlacement = { openRoomDetail(ROUTE_PLACEMENT) }
                        )
                    }

                    composable(ROUTE_AI_TRAINING) {
                        val drillGenState by viewModel.drillGenState.collectAsStateWithLifecycle()
                        val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
                        val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
                        com.example.ui.screens.AiTrainingScreen(
                            drillGenState = drillGenState,
                            tutorState = tutorState,
                            arenaState = arenaState,
                            onGenerateDrills = { viewModel.generateAdaptiveAiDrills() },
                            onAskCoach = { question -> viewModel.askSocraticCoach(question) },
                            onSelectArenaOption = { index -> viewModel.selectArenaOption(index) },
                            onSubmitArenaAnswer = { viewModel.submitArenaAnswer() },
                            onAdvanceArena = { viewModel.advanceArenaQuestion() },
                            onExit = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_SPEAK) {
                        val pronunciationDrills by viewModel.pronunciationDrills.collectAsStateWithLifecycle()
                        val speakingRecordings by viewModel.speakingRecordings.collectAsStateWithLifecycle()
                        val playingSpeakingRecordingId by viewModel.playingSpeakingRecordingId.collectAsStateWithLifecycle()
                        val naturalnessCoachState by viewModel.naturalnessCoachState.collectAsStateWithLifecycle()
                        val aiDiscussionTopic by viewModel.aiDiscussionTopic.collectAsStateWithLifecycle()
                        val aiSimulationTurn by viewModel.aiSimulationTurn.collectAsStateWithLifecycle()
                        controlState?.let { state ->
                            SpeakHomeScreen(
                                controlState = state,
                                naturalnessState = naturalnessCoachState,
                                onCoachNaturalness = viewModel::coachNaturalness,
                                onSaveCorrection = { option, originalUtterance ->
                                    viewModel.saveNaturalnessCorrection(option, originalUtterance)
                                },
                                onResetCoach = viewModel::resetNaturalnessCoach,
                                onPronunciationResult = viewModel::recordPronunciationResult,
                                onWordFeedback = viewModel::recordWordFeedback,
                                pronunciationDrills = pronunciationDrills,
                                speakingScenarios = remember { viewModel.getGoetheSpeakingScenarios() },
                                mediationScenarios = remember { viewModel.getMediationScenarios() },
                                aiDiscussionTopic = aiDiscussionTopic,
                                aiSimulationTurn = aiSimulationTurn,
                                onGenerateDiscussionTopic = { viewModel.generateDiscussionTopic() },
                                onGenerateSimulationTurn = { situation, personality, goal, turn, reply ->
                                    viewModel.generateSimulationTurn(situation, personality, goal, turn, reply)
                                },
                                // §4 Speaking review (30 Nov 2026, Instinct):
                                // consented recordings with playback + delete.
                                speakingRecordings = speakingRecordings,
                                playingRecordingId = playingSpeakingRecordingId,
                                onToggleRecordingPlayback = viewModel::toggleSpeakingRecordingPlayback,
                                onDeleteRecording = viewModel::deleteSpeakingRecording,
                                onStopRecordingPlayback = viewModel::stopSpeakingRecordingPlayback,
                                // SPEAK back (29 Nov 2026, experience direction §06/§10): the
                                // screen's DsBackAction ("Zurück", speak_back_btn) needs this
                                // wiring — DsBackAction + SPEAK + onBack land together.
                                onOpenBundestag = { navController.navigate(ROUTE_BUNDESTAG_SPRECHEN) },
                                onOpenLebenstage = { openRoomDetail(ROUTE_LEBENSTAGE) },
                                onBack = { popOrGoHome() }
                            )
                        }
                    }

                    composable(ROUTE_FORTSCHRITT) {
                        val progressionReport by viewModel.progressionReport.collectAsStateWithLifecycle()
                        val dailyActivity by viewModel.dailyActivity.collectAsStateWithLifecycle()
                        val learningObservations by viewModel.learningObservations.collectAsStateWithLifecycle()
                        val weeklyProgressReport by viewModel.weeklyProgressReport.collectAsStateWithLifecycle()
                        val learningInsights by viewModel.learningInsights.collectAsStateWithLifecycle()
                        FortschrittScreen(
                            proficiencyProfile = remember(state) { state.toProficiencyProfile() },
                            streakDays = state.streakDays,
                            dailyActivity = dailyActivity,
                            learningObservations = learningObservations,
                            weeklyProgressReport = weeklyProgressReport,
                            learningInsights = learningInsights,
                            progressionReport = progressionReport,
                            // Lane A (6 Dec 2026, worker 1, rc-7 item 1): pass the shared evidence
                            // report so recurring mistakes surface on Fortschritt too.
                            learnerEvidenceReport = controlState?.learnerEvidenceReport,
                            onOpenRoadmap = { openSubScreen(ROUTE_ROADMAP) },
                            onOpenTool = { route -> openRoomDetail(route) },
                            onOpenCheckIn = { openRoomDetail(ROUTE_CHECKIN) },
                            minutesToday = state.minutesToday,
                            dailyGoalMinutes = state.dailyGoalMinutes,
                            onBack = { popOrGoHome() },
                        )
                    }

                    // ── Lane H new features (2 Dec 2026, Instinct) ──────────────────
                    // Six feature screens, data comes from the existing viewModel state
                    // plus the ErrorJournal DataStore. Entries are reachable from the
                    // "Werkzeuge" section in Fortschritt.
                    composable(ROUTE_FEHLER_JOURNAL) {
                        val context = LocalContext.current
                        val journalRecords by produceState<List<com.example.domain.errorjournal.MistakeRecord>?>(null) {
                            value = com.example.data.settings.ErrorJournalStore.load(context.errorJournalDataStore)
                        }
                        // 12 Dec 2026: real sentences for the short grammar library under each mistake.
                        val clozeItems by produceState(emptyList<com.example.data.curriculum.GrammarClozeItem>()) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { com.example.data.curriculum.GrammarClozeLoader.load(context.applicationContext) }
                                    .getOrDefault(emptyList())
                            }
                        }
                        if (journalRecords == null) {
                            com.example.ui.screens.WorkshopLoadingScreen("Fehler-Journal", "Deine wiederkehrenden Muster.",
                                "Dein Fehler-Journal wird geladen …", "fehler_journal_loading", onBack = { popOrGoHome() })
                        }
                        journalRecords?.let { records ->
                            val nowSec = System.currentTimeMillis() / 1000
                            com.example.ui.screens.FehlerJournalScreen(
                                digest = com.example.domain.errorjournal.ErrorJournalEngine.digest(records, nowSec),
                                stats = com.example.domain.errorjournal.ErrorJournalEngine.stats(records),
                                onBack = { popOrGoHome() },
                                ruleFor = { r ->
                                    com.example.data.curriculum.GrammarLibrary.forMistake(r.category, r.wrongForm, r.correctForm, clozeItems)
                                },
                                topicFor = { r ->
                                    com.example.data.curriculum.GrammarLibraryTopics.forJournalMistake(r.category, r.wrongForm, r.correctForm)
                                },
                                onOpenTopic = { id -> navController.navigate(grammatikBibliothekRoute(id)) { launchSingleTop = true } },
                            )
                        }
                    }

                    // 12 Dec 2026 (owner wave 4): Fehlermuster, error patterns over weeks; rules open in the library.
                    composable(ROUTE_FEHLERMUSTER) {
                        val context = LocalContext.current
                        val rows by produceState<List<com.example.ui.screens.FehlermusterRow>?>(null) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { com.example.ui.screens.loadFehlermusterRows(context.applicationContext) }.getOrDefault(emptyList())
                            }
                        }
                        val current = rows
                        if (current == null) {
                            com.example.ui.screens.FehlermusterLoading(onBack = { popOrGoHome() })
                        } else {
                            com.example.ui.screens.FehlermusterScreen(
                                rows = current,
                                onBack = { popOrGoHome() },
                                onOpenTopic = { id -> navController.navigate(grammatikBibliothekRoute(id)) { launchSingleTop = true } },
                                onOpenLibrary = { navController.navigate(ROUTE_GRAMMATIK_BIBLIOTHEK) { launchSingleTop = true } },
                                onPractice = { openRoomDetail(ROUTE_SCHWACHSTELLEN) },
                            )
                        }
                    }

                    composable(
                        route = ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC,
                        arguments = listOf(
                            navArgument("topic") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStack ->
                        val context = LocalContext.current
                        val topicId = backStack.arguments?.getString("topic")
                        // Topics show at once; the real example sentences follow when the banks are loaded.
                        val entries by produceState(
                            com.example.data.curriculum.GrammarLibraryTopics.all.map { com.example.data.curriculum.GrammarTopicEntry(it, emptyList()) }
                        ) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                val items = runCatching { com.example.data.curriculum.GrammarClozeLoader.load(context.applicationContext) }
                                    .getOrDefault(emptyList())
                                com.example.data.curriculum.GrammarLibraryTopics.all.map {
                                    com.example.data.curriculum.GrammarLibraryTopics.entry(it, items)
                                }
                            }
                        }
                        com.example.ui.screens.GrammatikBibliothekScreen(
                            entries = entries,
                            openTopicId = topicId,
                            onBack = { popOrGoHome() },
                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                        )
                    }

                    composable(ROUTE_SCHWACHSTELLEN) {
                        val context = LocalContext.current
                        val scope = androidx.compose.runtime.rememberCoroutineScope()
                        val groups by produceState<List<com.example.domain.errorjournal.WeakSpotGroup>?>(null) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                val records = com.example.data.settings.ErrorJournalStore.load(context.errorJournalDataStore)
                                // FSRS signal: scheduled vocabulary cards (lapses, due) keyed by their German word/lemma.
                                val fsrs = runCatching {
                                    val db = com.example.data.local.AppDatabase.getInstance(context)
                                    val states = db.diagnosticDao().getAllSrsStatesOnce().associateBy { it.cardId }
                                    val now = System.currentTimeMillis()
                                    db.savedVocabularyDao().getAllOnce().flatMap { w ->
                                        val st = states[w.id] ?: return@flatMap emptyList()
                                        listOf(w.word, w.lemma).filter { it.isNotBlank() }.map {
                                            com.example.domain.errorjournal.FsrsDueItem(it, st.lapses, st.nextReviewAt <= now)
                                        }
                                    }
                                }.getOrDefault(emptyList())
                                com.example.domain.errorjournal.WeakSpotQueue.build(records, fsrs, System.currentTimeMillis() / 1000)
                            }
                        }
                        val ranks = com.example.ui.screens.rememberFrequencyRanks()
                        if (groups == null) {
                            com.example.ui.screens.WorkshopLoadingScreen("Schwachstellen", "Das übst du jetzt.",
                                "Deine Schwachstellen werden geladen …", "weakspot_loading", onBack = { popOrGoHome() })
                        }
                        groups?.let { g ->
                            com.example.ui.screens.SchwachstellenScreen(
                                groups = g,
                                texts = com.example.data.resource.LiveTextPool.snapshot().map { it.text },
                                // GAP, CONNECTOR and PREPOSITION are multiple choice; WORD_ORDER is not rendered in this round. Clause kinds work without ranks.
                                picker = com.example.domain.engine.SessionExercisePicker.default(
                                    ranks,
                                    setOf(
                                        com.example.domain.engine.ArticleExerciseKind.PREPOSITION,
                                        com.example.domain.engine.ArticleExerciseKind.CONNECTOR,
                                        com.example.domain.engine.ArticleExerciseKind.GAP,
                                    ),
                                ),
                                onMastered = { key ->
                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        runCatching { com.example.data.settings.ErrorJournalStore.markMastered(context.errorJournalDataStore, key) }
                                    }
                                },
                                onCorrectForm = { form -> viewModel.journalCorrectForm(form) },
                                onBack = { popOrGoHome() },
                            )
                        }
                    }

                    composable(ROUTE_AUSSPRACHE) {
                        // Loading, empty/error with retry and back live in the route (7 Dec 2026).
                        com.example.ui.screens.AussprachePracticeRoute(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_WORT_SICHTUNGEN) {
                        val context = LocalContext.current
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
                        // Loaded off the main path (3 Dec 2026, Instinct): the full cached
                        // article body is used when one was fetched, otherwise the
                        // title/summary/context fallback. Published dates that fail to
                        // parse stay 0 and the screen hides them instead of showing 1970.
                        val sightings by produceState<List<com.example.domain.wordsightings.WordSighting>?>(
                            null,
                            savedWords,
                            exploreState.report,
                        ) {
                            val words = savedWords.map {
                                com.example.domain.wordsightings.SavedWord(
                                    lemma = it.word.lemma.ifBlank { it.word.word },
                                    forms = listOf(it.word.lemma, it.word.word).filter { f -> f.isNotBlank() }.distinct(),
                                )
                            }
                            val resources = exploreState.report?.resources.orEmpty()
                            val articleDao = runCatching {
                                com.example.data.local.AppDatabase.getInstance(context).cachedArticleDao()
                            }.getOrNull()
                            val feedItems = resources.map { res ->
                                val body = articleDao?.let { dao ->
                                    runCatching { dao.get(res.url)?.body }.getOrNull()
                                }
                                com.example.domain.wordsightings.FeedItem(
                                    id = res.id,
                                    source = res.sourceName,
                                    title = res.title,
                                    text = if (!body.isNullOrBlank()) {
                                        body
                                    } else {
                                        listOf(res.title, res.summaryDe, res.sourceTextContextDe.orEmpty()).joinToString("\n")
                                    },
                                    publishedEpochSec = res.publishedAt?.let { p ->
                                        runCatching { java.time.OffsetDateTime.parse(p).toEpochSecond() }.getOrNull()
                                            ?: runCatching { java.time.LocalDate.parse(p).atStartOfDay(java.time.ZoneOffset.UTC).toEpochSecond() }.getOrNull()
                                    } ?: 0L,
                                    url = res.url.ifBlank { null },
                                )
                            }
                            value = com.example.domain.wordsightings.WordSightingsEngine
                                .findSightings(words, feedItems).values.flatten()
                        }
                        sightings?.let {
                            com.example.ui.screens.WortSichtungenScreen(
                                sightings = it,
                                onBack = { popOrGoHome() },
                            )
                        }
                    }

                    composable(ROUTE_EXAM_TRAINING) {
                        // Exams are hidden (ExamFeature.enabled=false): a stray navigate() must not reach them.
                        if (!com.example.ExamFeature.enabled) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { popOrGoHome() }
                            return@composable
                        }
                        val audioController = com.example.audio.rememberHybridC1AudioController()
                        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { audioController.stop() } }
                        com.example.ui.screens.ExamTrainingScreen(
                            onBack = { audioController.stop(); popOrGoHome() },
                            onSpeak = { script, taskId -> audioController.speakMissionTranscript(script, "exam_$taskId") },
                            onOpenModelltest = { openSubScreen(ROUTE_EXAM_MOCK) },
                            onOpenModelltestGoethe = { openSubScreen(ROUTE_EXAM_MOCK_GOETHE) },
                        )
                    }

                    schnellHoerenRoute(
                        onBack = { popOrGoHome() },
                        onMiss = { wrong, correct ->
                            viewModel.journalMistake(
                                com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                com.example.domain.errorjournal.MistakeSkill.LISTENING,
                                wrong,
                                correct,
                                "Schnell-Hören",
                            )
                        }
                    )

                    composable(ROUTE_HOERBUCH) {
                        LaunchedEffect(Unit) { com.example.ui.screens.stampHoerbuchOpened(appContext) }
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        com.example.ui.screens.HoerbuchScreen(
                            onBack = { popOrGoHome() },
                            wordLookupState = wordLookupState,
                            sentenceTranslationState = sentenceTranslationState,
                            onWordTapped = { word, sentence, sourceTitle -> viewModel.lookupTappedWord(word, sentence, sourceTitle) },
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord,
                            onPronunciationResult = viewModel::recordPronunciationResult,
                            onMiss = { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING,
                                    wrong,
                                    correct,
                                    "Hörbuch-Diktat",
                                )
                            }
                        )
                    }

                    // Podcasts (8 Dec 2026): curated free German podcasts, streamed (never copied), with
                    // licence and transcript status on every card. 4-arg word tap carries the source page.
                    listOf(ROUTE_PODCASTS, ROUTE_VIDEO_CATALOGUE).forEach { route ->
                    composable(route) { entry ->
                        val video = route == ROUTE_VIDEO_CATALOGUE
                        val cameFromExplore = remember(entry) {
                            !video && navController.previousBackStackEntry?.destination?.route == ROUTE_EXPLORE
                        }
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        // 12 Dec 2026: answers to the rule-made transcript exercises count as listening evidence.
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.example.ui.ds.LocalNavAnimatedVisibilityScope provides this.takeIf { cameFromExplore },
                            com.example.ui.screens.LocalTranscriptExerciseAnswered provides { ex, picked, ok ->
                                if (ok) viewModel.journalCorrectForm(ex.answer)
                                else viewModel.journalMistake(
                                    ex.mistakeCategory,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING, picked, ex.answer, ex.sentence
                                )
                            },
                            com.example.ui.screens.LocalTranscriptDictationMiss provides { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING, wrong, correct, "Schnell-Diktat"
                                )
                            }
                        ) {
                            com.example.ui.screens.PodcastsScreen(
                                onBack = { popOrGoHome() },
                                wordLookupState = wordLookupState,
                                sentenceTranslationState = sentenceTranslationState,
                                onWordTapped = viewModel::lookupTappedWord,
                                onSaveTappedWord = viewModel::saveTappedWord,
                                onDismissWordSheet = viewModel::dismissWordLookup,
                                onTranslateSentence = viewModel::translateActiveSentence,
                                onSpeakWord = viewModel::speakGermanWord,
                                videoFeeds = if (video) com.example.audio.VideoFeedLibrary.feeds else emptyList(),
                                youTubeChannels = if (video) com.example.youtube.YouTubeChannelRegistry.channels else emptyList(),
                                initialYouTubeChannelId = pendingYouTubeChannel.takeIf { video },
                                videoOnly = video,
                                onYouTubeChannelConsumed = { pendingYouTubeChannel = null },
                                continueExploreCover = cameFromExplore
                            )
                        }
                    }

                    }

                    composable(ROUTE_STUDIO_RETELL) {
                        val consent by viewModel.voiceRecordingConsent.collectAsStateWithLifecycle()
                        com.example.ui.screens.StudioRetellScreen(
                            onBack = { popOrGoHome() },
                            consent = consent,
                            onConsent = { viewModel.setVoiceRecordingConsent(true) }
                        )
                    }

                    // Nachsprechen (7 Dec 2026): the real-voice shadowing round, opened straight from Studio
                    // (it used to be reachable only through Hörbuch). Same screen and same pronunciation hook.
                    composable(ROUTE_NACHSPRECHEN) {
                        com.example.ui.screens.HoerbuchShadowingScreen(
                            onBack = { popOrGoHome() },
                            onPronunciationResult = viewModel::recordPronunciationResult
                        )
                    }

                    // Alltagsdeutsch (12 Dec 2026): everyday spoken German, the owner's core. Misses go to the error
                    // journal as speaking register mistakes; dictation misses as listening, like the Schnell-Diktat.
                    composable(ROUTE_ALLTAGSDEUTSCH) {
                        val naturalnessCoachState by viewModel.naturalnessCoachState.collectAsStateWithLifecycle()
                        com.example.ui.screens.AlltagsdeutschScreen(
                            onBack = { popOrGoHome() },
                            onSpeak = viewModel::speakGermanWord,
                            onMissedPhrase = { wrong, natural, ctx ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.REGISTER,
                                    com.example.domain.errorjournal.MistakeSkill.SPEAKING, wrong, natural, ctx
                                )
                            },
                            onUsedPhrase = { viewModel.journalCorrectForm(it) },
                            onDictationMiss = { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING, wrong, correct, "Alltagsdeutsch: Hören"
                                )
                            },
                            naturalnessState = naturalnessCoachState,
                            onCoachNaturalness = viewModel::coachNaturalness,
                            onResetCoach = viewModel::resetNaturalnessCoach,
                            onOpenLebenstage = { navController.navigate(ROUTE_LEBENSTAGE) }
                        )
                    }

                    // Lebenstage (13 Dec 2026): story days from the learner's week. Journal hooks as in Alltagsdeutsch;
                    // KI conversation corrections go in as speaking mistakes on the learner's tap.
                    composable(ROUTE_LEBENSTAGE) {
                        com.example.ui.screens.LebenstageRoute(
                            onBack = { popOrGoHome() },
                            onSpeak = viewModel::speakGermanWord,
                            onMissedPhrase = { wrong, natural, ctx ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.REGISTER,
                                    com.example.domain.errorjournal.MistakeSkill.SPEAKING, wrong, natural, ctx
                                )
                            },
                            onUsedPhrase = { viewModel.journalCorrectForm(it) },
                            onDictationMiss = { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING, wrong, correct, "Lebenstag: Hören"
                                )
                            },
                            onJournal = { category, wrong, correct, ctx ->
                                viewModel.journalMistake(category, com.example.domain.errorjournal.MistakeSkill.SPEAKING, wrong, correct, ctx)
                            }
                        )
                    }

                    composable(ROUTE_LESETEXTE) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        com.example.ui.screens.LesetexteScreen(
                            onBack = { popOrGoHome() },
                            wordLookupState = wordLookupState,
                            sentenceTranslationState = sentenceTranslationState,
                            onWordTapped = { word, sentence, sourceTitle -> viewModel.lookupTappedWord(word, sentence, sourceTitle) },
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord,
                            onExerciseAnswered = { ex, picked, ok ->
                                if (ok) viewModel.journalCorrectForm(ex.answer)
                                else viewModel.journalMistake(
                                    ex.mistakeCategory,
                                    com.example.domain.errorjournal.MistakeSkill.READING, picked, ex.answer, ex.sentence
                                )
                            }
                        )
                    }

                    composable(ROUTE_MEINE_QUELLEN) {
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        com.example.ui.screens.MeineQuellenScreen(
                            onBack = { popOrGoHome() },
                            initialInput = sharedText,
                            onInitialInputConsumed = onSharedTextConsumed,
                            wordLookupState = wordLookupState,
                            sentenceTranslationState = sentenceTranslationState,
                            onWordTapped = { word, sentence, sourceTitle -> viewModel.lookupTappedWord(word, sentence, sourceTitle) },
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord,
                            onExerciseAnswered = { ex, picked, ok ->
                                if (ok) viewModel.journalCorrectForm(ex.answer)
                                else viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.WORD_CHOICE,
                                    com.example.domain.errorjournal.MistakeSkill.READING, picked, ex.answer, ex.sentence
                                )
                            }
                        )
                    }

                    composable(ROUTE_HOEREN_UEBUNG) {
                        com.example.ui.screens.HoerenUebungScreen(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_SCHREIBEN_AUFGABEN) {
                        com.example.ui.screens.SchreibenAufgabenScreen(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_EXAM_MOCK_GOETHE) {
                        // Exams are hidden (ExamFeature.enabled=false): a stray navigate() must not reach them.
                        if (!com.example.ExamFeature.enabled) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { popOrGoHome() }
                            return@composable
                        }
                        com.example.ui.screens.GoetheModelltestScreen(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_EXAM_MOCK) {
                        // Exams are hidden (ExamFeature.enabled=false): a stray navigate() must not reach them.
                        if (!com.example.ExamFeature.enabled) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { popOrGoHome() }
                            return@composable
                        }
                        val audioController = com.example.audio.rememberHybridC1AudioController()
                        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { audioController.stop() } }
                        com.example.ui.screens.ExamMockScreen(
                            onBack = { audioController.stop(); popOrGoHome() },
                            onSpeak = { script, taskId -> audioController.speakMissionTranscript(script, "exam_mock_$taskId") },
                        )
                    }

                    composable(ROUTE_DIKTAT_BANK) {
                        // 7 Dec 2026: misses used to be dropped here (onMiss defaulted to a no-op); they now reach the Fehler-Journal like Diktat.
                        com.example.ui.screens.DiktatBankScreen(
                            onBack = { popOrGoHome() },
                            onMiss = { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING,
                                    wrong,
                                    correct,
                                    "Diktat mit Aufnahmen",
                                )
                            }
                        )
                    }

                    composable(ROUTE_SATZORDNUNG) {
                        com.example.ui.screens.SatzordnungScreen(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_BUNDESTAG_SPRECHEN) {
                        com.example.ui.screens.BundestagSprechenScreen(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_DIKTAT) {
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        val reference = remember(savedWords) {
                            savedWords.map { it.word }
                                .filter { it.exampleDe.trim().split(Regex("\\s+")).size >= 4 }
                                .randomOrNull()?.exampleDe
                                ?: savedWords.map { it.word }
                                    .filter { it.contextSentence.trim().split(Regex("\\s+")).size >= 4 }
                                    .randomOrNull()?.contextSentence
                                ?: ""
                        }
                        com.example.ui.screens.DiktatScreen(
                            reference = reference,
                            onBack = { popOrGoHome() },
                            onPlayAudio = { viewModel.speakGermanWord(reference) },
                            onMiss = { wrong, correct ->
                                viewModel.journalMistake(
                                    com.example.domain.errorjournal.MistakeCategory.SPELLING,
                                    com.example.domain.errorjournal.MistakeSkill.LISTENING,
                                    wrong,
                                    correct,
                                    "Diktat: $reference",
                                )
                            },
                        )
                    }

                    composable(ROUTE_GRAMMATIK_FAELLIG) {
                        val retention by viewModel.targetRetention.collectAsStateWithLifecycle()
                        com.example.ui.screens.GrammarFaelligRoute(
                            targetRetention = retention,
                            onBack = { popOrGoHome() },
                        )
                    }

                    composable(ROUTE_REVIEW_QUEUE) {
                        com.example.ui.screens.HumanReviewRoute(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_LEECHES) {
                        com.example.ui.screens.LeechRemediationRoute(onBack = { popOrGoHome() })
                    }

                    composable(ROUTE_REGISTER_LEITER) {
                        com.example.ui.screens.RegisterLeiterScreen(
                            onBack = { popOrGoHome() },
                        )
                    }

                    composable(ROUTE_SRS_PROGNOSE) {
                        val context = LocalContext.current
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        // Capacity comes from the learner's own review history
                        // (srs_card_state.lastReviewedAt), not a hardcoded number
                        // (3 Dec 2026, Instinct).
                        val forecast by produceState<com.example.domain.reviewforecast.ReviewForecast?>(
                            null,
                            savedWords,
                        ) {
                            val nowSec = System.currentTimeMillis() / 1000
                            val reviewedAt = runCatching {
                                com.example.data.local.AppDatabase.getInstance(context)
                                    .diagnosticDao()
                                    .getAllSrsStatesOnce()
                                    .map { it.lastReviewedAt }
                                    .filter { it > 0L }
                            }.getOrDefault(emptyList())
                            val capacity = com.example.domain.reviewforecast.ReviewForecastEngine
                                .suggestDailyCapacity(reviewedAt, nowSec)
                            value = com.example.domain.reviewforecast.ReviewForecastEngine.forecast(
                                dueEpochSecs = savedWords.mapNotNull { it.nextReviewAt }.map { it / 1000 },
                                nowEpochSec = nowSec,
                                dailyCapacity = capacity,
                            )
                        }
                        forecast?.let {
                            com.example.ui.screens.ReviewForecastScreen(
                                forecast = it,
                                onBack = { popOrGoHome() },
                                // Audit B1 (3 Dec 2026, Instinct, lane I): "Wiederholungen starten"
                                // landed on Profil; the due-review workshop is Ueben.
                                onStartReview = { openSubScreen(ROUTE_UBEN) },
                            )
                        }
                    }

                    composable(ROUTE_WOCHEN_BRIEF) {
                        val context = LocalContext.current
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        val learningObservations by viewModel.learningObservations.collectAsStateWithLifecycle()
                        val lessonStages by viewModel.authenticLessonStages.collectAsStateWithLifecycle()
                        val journalRecords by produceState<List<com.example.domain.errorjournal.MistakeRecord>?>(null) {
                            value = com.example.data.settings.ErrorJournalStore.load(context.errorJournalDataStore)
                        }
                        journalRecords?.let { records ->
                            val stats = com.example.domain.errorjournal.ErrorJournalEngine.stats(records)
                            // Bug sweep 12 Dec 2026: java.time needs API 26 (minSdk 24, no desugaring), so the Wochenbrief
                            // crashed on Android 7.x. Calendar gives the same local week start and ISO week number.
                            val now = java.util.Calendar.getInstance().apply {
                                firstDayOfWeek = java.util.Calendar.MONDAY
                                minimalDaysInFirstWeek = 4
                            }
                            val isoWeek = now.get(java.util.Calendar.WEEK_OF_YEAR)
                            val weekStartMillis = (now.clone() as java.util.Calendar).apply {
                                add(java.util.Calendar.DAY_OF_YEAR, -6)
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.timeInMillis
                            val weekStartEpochSec = weekStartMillis / 1000
                            val nowEpochSec = System.currentTimeMillis() / 1000
                            // Real inputs only (3 Dec 2026, Instinct): sessions = distinct
                            // session ids with scored evidence this week; minutes = estimated
                            // minutes of authentic lesson stages completed this week; words =
                            // saved this week by createdAt; mistakesNew = journal records first
                            // seen this week.
                            val weekObservations = learningObservations.filter { it.createdAt >= weekStartMillis }
                            val sessionsThisWeek = weekObservations.mapNotNull { it.sessionId }.distinct().size
                            val minutesThisWeek = lessonStages
                                .filter { it.status == "COMPLETED" && (it.completedAt ?: 0L) >= weekStartMillis }
                                .sumOf { it.estimatedMinutes }
                            val wordsSavedThisWeek = savedWords.count { it.word.createdAt >= weekStartMillis }
                            val digest = com.example.domain.errorjournal.ErrorJournalEngine
                                .digest(records, nowEpochSec, limit = 3)
                            val topThemes = digest.map { entry ->
                                com.example.ui.screens.journalCategoryLabel(entry.record.category)
                            }
                            val dueReviews = savedWords.count {
                                ((it.nextReviewAt ?: Long.MAX_VALUE) / 1000) <= nowEpochSec
                            }
                            val focus = com.example.domain.weeklyletter.WeeklyLetterFocus.choose(
                                topMistakeThemes = topThemes,
                                sessionsThisWeek = sessionsThisWeek,
                                dueReviews = dueReviews,
                            )
                            val letterContext = com.example.domain.weeklyletter.WeeklyLetterContext(
                                learnerName = "",
                                weekLabel = "KW $isoWeek",
                                sessionsCompleted = sessionsThisWeek,
                                minutesLearned = minutesThisWeek,
                                wordsSaved = wordsSavedThisWeek,
                                mistakesNew = records.count { it.firstSeenEpochSec >= weekStartEpochSec },
                                mistakesMastered = stats.mastered,
                                topMistakeThemes = topThemes,
                                nextWeekFocus = focus,
                            )
                            // Weekly recap (12 Dec 2026): measured ability, fast speech, phrases, recurring mistakes.
                            val recap by produceState<com.example.domain.weeklyletter.WeeklyRecapComposer.Recap?>(null, weekStartMillis / 86_400_000L) {
                                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        val (observations, ledger) = viewModel.diagnosticController.weeklyRecapInputs()
                                        com.example.domain.weeklyletter.WeeklyRecapComposer.compose(
                                            observations = observations,
                                            fastSpeech = com.example.FastSpeechLog.load(context),
                                            phrases = com.example.AlltagUseReader.load(context),
                                            mistakes = ledger,
                                            weekStartMs = weekStartMillis,
                                            nowMs = System.currentTimeMillis(),
                                        )
                                    }.getOrNull()
                                }
                            }
                            com.example.ui.screens.WochenBriefScreen(
                                letter = com.example.domain.weeklyletter.WeeklyLetterComposer.compose(letterContext),
                                onBack = { popOrGoHome() },
                                recap = recap,
                            )
                        }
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
                        val spontaneousEvalState by viewModel.spontaneousEvalState.collectAsStateWithLifecycle()
                        val situationEvalState by viewModel.situationEvalState.collectAsStateWithLifecycle()
                        val adaptiveProductionEval by viewModel.adaptiveProductionEval.collectAsStateWithLifecycle()
                        val writingEvalState by viewModel.writingState.collectAsStateWithLifecycle()
                        val authenticAssessmentState by viewModel.authenticAssessmentState.collectAsStateWithLifecycle()
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val sentenceTranslationState by viewModel.sentenceTranslationState.collectAsStateWithLifecycle()
                        // articleReaderState is hoisted above (dock decision) — reused here.
                        val postSessionAdaptation by viewModel.postSessionAdaptation.collectAsStateWithLifecycle()
                        val startIndex = backStack.arguments?.getInt("startIndex") ?: 0
                        val progress by viewModel.sessionProgress.collectAsStateWithLifecycle()
                        val length by viewModel.sessionLength.collectAsStateWithLifecycle()
                        val restore = viewModel.sessionRestorePlan(state.dailySessionQueue, length, progress)
                        Box(modifier = Modifier.fillMaxSize()) {
                        SessionPlayerScreen(
                            controlState = state,
                            initialBeatIndex = startIndex,
                            spontaneousEvalState = spontaneousEvalState,
                            situationEvalState = situationEvalState,
                            adaptiveProductionEvalState = adaptiveProductionEval,
                            writingEvalState = writingEvalState,
                            authenticAssessmentState = authenticAssessmentState,
                            wordLookupState = wordLookupState,
                            onWordTapped = viewModel::lookupTappedWord,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            postSessionAdaptation = postSessionAdaptation,
                            onOpenCoachDebrief = {
                                viewModel.prepareNextStintForDebrief { offset ->
                                    if (navController.currentDestination?.route == ROUTE_SESSION) {
                                        navController.navigate(ROUTE_DEBRIEF) { launchSingleTop = true }
                                        if (offset != null) navController.currentBackStackEntry?.savedStateHandle?.set("debrief_next_offset", offset)
                                    }
                                }
                            },
                            onBeatCompleted = { exId, beat ->
                                viewModel.recordPersonalizedBeat(exId, beat)
                            },
                            restoredCompletedBeatIds = restore.completedBeatIds,
                            restoredSkippedBeatIds = restore.skippedBeatIds,
                            onSessionBeatNavigated = viewModel::recordSessionBeatNavigated,
                            onSessionBeatSkipped = viewModel::recordSessionBeatSkipped,
                            onRecordReadingResult = viewModel::recordReadingCardResult,
                            pilotResumeStageLoader = { unitId, onResult ->
                                viewModel.loadPilotResumeStage(unitId, onResult)
                            },
                            onPilotStageAdvanced = { unitId, stage ->
                                viewModel.recordPilotSectionCheckpoint(unitId, stage)
                            },
                            onPilotMediaQuizResult = { unitId, mediaKind, firstChoice, total ->
                                viewModel.recordPilotMediaQuizResult(unitId, mediaKind, firstChoice, total)
                            },
                            onListeningFreeResponse = { missionId, mode, text ->
                                viewModel.recordListeningFreeResponse(missionId, mode, text)
                            },
                            onPilotPuzzleFirstWrong = { unitId, pillarId, submitted, target, rule ->
                                viewModel.recordPilotPuzzleFirstWrong(unitId, pillarId, submitted, target, rule)
                            },
                            onPilotPuzzleSolved = { unitId ->
                                viewModel.recordPilotPuzzleSolved(unitId)
                            },
                            onPilotRecallFirstChoice = { unitId, pillarId, prompt, chosen, correct, explanation, isCorrect ->
                                viewModel.recordPilotRecallFirstChoice(unitId, pillarId, prompt, chosen, correct, explanation, isCorrect)
                            },
                            onPilotContextFirstChoice = { unitId, trackId, pillarId, chosen, correct, scene, hint, isCorrect ->
                                viewModel.recordPilotContextFirstChoice(unitId, trackId, pillarId, chosen, correct, scene, hint, isCorrect)
                            },
                            onSlideCheckpoint = { pillar, slideIndex, correct, skill ->
                                viewModel.recordSlideSeen(pillar, slideIndex, correct, skill)
                            },
                            onDailyGrammarCheckpoint = viewModel::recordDailyGrammarCheckpoint,
                            restoredAssessmentWindowStartMs = restore.startedAtMs,
                            onEvaluateSpontaneous = { exercise, reply ->
                                viewModel.evaluateSpontaneousExercise(exercise, reply)
                            },
                            onResetSpontaneousEval = {
                                viewModel.resetSpontaneousEval()
                            },
                            onAssessVocabulary = viewModel::assessVocabularyProduction,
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
                            onBeginAuthenticStage = viewModel::beginAuthenticLessonStage,
                            onSubmitAuthenticStage = viewModel::submitAuthenticLessonStage,
                            onCompleteAuthenticPreparation = viewModel::completeAuthenticLessonPreparation,
                            onResetAuthenticAssessment = viewModel::resetAuthenticAssessment,
                            onEvaluateWriting = { text, topic, isRevision, previous ->
                                viewModel.evaluateWriting(text, topic, isRevision, previous)
                            },
                            onRetryWriting = { topic ->
                                // Re-evaluate the kept draft: the ViewModel holds the last
                                // submitted text for exactly this retry path.
                                viewModel.retryLastWritingEvaluation(topic ?: "")
                            },
                            onSaveWritingSubmission = viewModel::saveWritingSubmission,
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
                                openSubScreen(ROUTE_PROFILE)
                            },
                            onExitToHome = {
                                if (!navController.popBackStack(ROUTE_HUB, inclusive = false)) {
                                    navigateTop(ROUTE_HUB)
                                }
                            },
                            onOpenLessonArticle = viewModel::openLessonArticle
                        )
                        // Native article reader overlay for lesson-anchored reading beats
                        com.example.ui.screens.ArticleReaderOverlay(
                            state = articleReaderState,
                            wordLookupState = wordLookupState,
                            onWordTapped = viewModel::lookupTappedWord,
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            sentenceTranslationState = sentenceTranslationState,
                            onTranslateSentence = viewModel::translateActiveSentence,
                            onSpeakWord = viewModel::speakGermanWord,
                            onClose = viewModel::dismissArticleReader,
                            onOpenOriginal = { url -> uriHandler.openUri(url) },
                            onExerciseAnswered = { ex, picked, ok ->
                                if (ok) viewModel.journalCorrectForm(ex.answer)
                                else viewModel.journalMistake(
                                    ex.mistakeCategory,
                                    com.example.domain.errorjournal.MistakeSkill.READING, picked, ex.answer, ex.sentence
                                )
                            },
                            onOpenSourceStory = { resourceId ->
                                navController.navigate("story/source/${android.net.Uri.encode(resourceId)}")
                            }
                        )
                        }
                    }

                    composable(ROUTE_DEBRIEF) { backStack ->
                        val sessionRoute = navController.previousBackStackEntry?.destination?.route
                        val expectedNextOffset by backStack.savedStateHandle.getStateFlow<Int?>("debrief_next_offset", null).collectAsStateWithLifecycle()
                        val length by viewModel.sessionLength.collectAsStateWithLifecycle()
                        val progress by viewModel.sessionProgress.collectAsStateWithLifecycle()
                        val nextTitle = if (sessionRoute == ROUTE_SESSION && state.dailyStintOffset == expectedNextOffset) {
                            val resolved = viewModel.sessionRestorePlan(state.dailySessionQueue, length, progress)
                            com.example.ui.screens.heutePath(state.dailySessionQueue, resolved.completedBeatIds, resolved.skippedBeatIds)
                                ?.nextBeat?.let(com.example.ui.screens.SessionStepTitles::dailyCover)
                        } else null
                        val closeDebrief: () -> Unit = {
                            if (sessionRoute == ROUTE_SESSION) {
                                // A completed in-flow session returns to its caller, not to
                                // a second completion screen. Debriefs opened from Coach
                                // or elsewhere still return one destination.
                                if (expectedNextOffset == null) viewModel.advanceStintCycle() else viewModel.prepareNewSession()
                                if (!navController.popBackStack(ROUTE_SESSION, inclusive = true)) popOrGoHome()
                            } else popOrGoHome()
                        }
                        androidx.activity.compose.BackHandler(onBack = closeDebrief)
                        val adaptation = viewModel.postSessionAdaptation.collectAsStateWithLifecycle().value
                        val restoredDebrief = viewModel.lastCoachDebrief.collectAsStateWithLifecycle().value
                        val debrief = adaptation?.coachDebrief ?: restoredDebrief
                        val savedResponse = viewModel.lastCoachResponseFor(debrief?.sessionId)
                        if (debrief != null) {
                            com.example.ui.screens.CoachDebriefScreen(
                                debrief = debrief,
                                onAccept = { viewModel.recordCoachPlanResponse(true, emptyList(), null) },
                                onAdjust = { changes -> viewModel.recordCoachPlanResponse(false, changes, null) },
                                onDisagree = { text -> viewModel.recordCoachPlanResponse(false, emptyList(), text) },
                                onClose = closeDebrief,
                                adjustmentSummaryDe = adaptation?.coachAdjustmentSummaryDe,
                                savedResponse = savedResponse,
                                stepsDone = adaptation?.completedSectorsCount,
                                resolvedNextLessonTitle = nextTitle,
                                currentNextLessonPending = sessionRoute == ROUTE_SESSION && expectedNextOffset != null && state.dailyStintOffset != expectedNextOffset
                            )
                        } else {
                            // No debrief evidence yet: return home honestly.
                            LaunchedEffect(Unit) { closeDebrief() }
                        }
                    }

                    composable(
                        route = ROUTE_SOURCE_STORY,
                        arguments = listOf(navArgument("resourceId") { type = NavType.StringType })
                    ) { backStack ->
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        val storyInterests by viewModel.effectiveInterests.collectAsStateWithLifecycle()
                        com.example.ui.screens.PublisherSourceStoryRoute(
                            interestTopics = storyInterests,
                            resourceId = backStack.arguments?.getString("resourceId").orEmpty(),
                            wordLookupState = wordLookupState,
                            onWordTapped = { word, sentence, sourceTitle, sourceUrl ->
                                viewModel.lookupTappedWord(word, sentence, sourceTitle, sourceUrl)
                            },
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onClose = { popOrGoHome() }
                        )
                    }

                    composable(
                        route = ROUTE_STORY,
                        arguments = listOf(navArgument("scenarioId") { type = NavType.StringType })
                    ) { backStack ->
                        val wordLookupState by viewModel.wordLookupState.collectAsStateWithLifecycle()
                        com.example.ui.screens.StoryRoute(
                            scenarioId = backStack.arguments?.getString("scenarioId").orEmpty(),
                            wordLookupState = wordLookupState,
                            onWordTapped = { word, sentence -> viewModel.lookupTappedWord(word, sentence) },
                            onSaveTappedWord = viewModel::saveTappedWord,
                            onDismissWordSheet = viewModel::dismissWordLookup,
                            onClose = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_ROADMAP) {
                        val artPkg = LocalContext.current.packageName
                        fun artUri(name: String) = "android.resource://$artPkg/drawable/$name"
                        RoadmapPathScreen(
                            controlState = state,
                            onBack = { popOrGoHome() },
                            onStartCurrentUnit = {
                                viewModel.startSessionWithDuration(state.dailyGoalMinutes) {
                                    openSubScreen("session?startIndex=0")
                                }
                            },
                            unitImageUrls = mapOf(
                                "s0-profile" to artUri("unit_s0_profile"),
                                "s0-diagnose" to artUri("unit_s0_diagnose"),
                                "s0-repair" to artUri("unit_s0_repair"),
                                "s0-retrieve" to artUri("unit_s0_retrieve"),
                                "s1-explain" to artUri("unit_s1_explain"),
                                "s1-justify" to artUri("unit_s1_justify"),
                                "s1-uncertainty" to artUri("unit_s1_uncertainty"),
                                "s1-feedback" to artUri("unit_s1_feedback"),
                                "s2-summarise" to artUri("unit_s2_summarise"),
                                "s2-mediate" to artUri("unit_s2_mediate"),
                                "s2-register" to artUri("unit_s2_register"),
                                "s3-negotiate" to artUri("unit_s3_negotiate"),
                                "s3-disagree" to artUri("unit_s3_disagree"),
                                "s3-deescalate" to artUri("unit_s3_deescalate"),
                                "s3-agree" to artUri("unit_s3_agree"),
                                "s4-challenge" to artUri("unit_s4_challenge"),
                                "s4-argument" to artUri("unit_s4_argument"),
                                "s4-present" to artUri("unit_s4_present"),
                                "s4-ethics" to artUri("unit_s4_ethics"),
                                "s5-nuance" to artUri("unit_s5_nuance"),
                                "s5-revise" to artUri("unit_s5_revise"),
                                "s5-spontaneous" to artUri("unit_s5_spontaneous"),
                                "s5-facilitate" to artUri("unit_s5_facilitate"),
                                "s6-general" to artUri("unit_s6_general"),
                                "s6-specialist" to artUri("unit_s6_specialist"),
                                "s6-retention" to artUri("unit_s6_retention"),
                                "s6-checkpoint" to artUri("unit_s6_checkpoint"),
                                "c1x-explain-passive" to artUri("unit_c1x_explain_passive"),
                                "c1x-explain-participles" to artUri("unit_c1x_explain_participles"),
                                "c1x-data-evidence" to artUri("unit_c1x_data_evidence"),
                                "c1x-data-percent" to artUri("unit_c1x_data_percent"),
                                "c1x-summarise-attribution" to artUri("unit_c1x_summarise_attribution"),
                                "c1x-argument-concession" to artUri("unit_c1x_argument_concession"),
                                "c1x-revise-cohesion" to artUri("unit_c1x_revise_cohesion"),
                                "c1x-mediate-health" to artUri("unit_c1x_mediate_health"),
                                "c1x-exp-01" to artUri("unit_c1x_exp_01"),
                                "c1x-exp-02" to artUri("unit_c1x_exp_02"),
                                "c1x-exp-03" to artUri("unit_c1x_exp_03"),
                                "c1x-exp-04" to artUri("unit_c1x_exp_04"),
                                "c1x-exp-05" to artUri("unit_c1x_exp_05"),
                                "c1x-exp-06" to artUri("unit_c1x_exp_06"),
                                "c1x-exp-07" to artUri("unit_c1x_exp_07"),
                                "c1x-exp-08" to artUri("unit_c1x_exp_08"),
                                "c1x-exp-09" to artUri("unit_c1x_exp_09"),
                                "c1x-exp-10" to artUri("unit_c1x_exp_10")
                            ),
                            stageImageUrls = mapOf(
                                0 to artUri("chapter_stage0"),
                                1 to artUri("chapter_stage1"),
                                2 to artUri("chapter_stage2"),
                                3 to artUri("chapter_stage3"),
                                4 to artUri("chapter_stage4"),
                                5 to artUri("chapter_stage5"),
                                6 to artUri("chapter_stage6")
                            )
                        )
                    }

                    composable(ROUTE_EXAM) {
                        // Exams are hidden (ExamFeature.enabled=false): a stray navigate() must not reach them.
                        if (!com.example.ExamFeature.enabled) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { popOrGoHome() }
                            return@composable
                        }
                        val examRepo = remember {
                            com.example.data.curriculum.C1CurriculumRepository.getInstance(appContext)
                        }
                        // Fachgebiet (3 Dec 2026, Instinct): the profile orders the
                        // task pools, so the assembled paper prefers contexts in the
                        // user's field. Scoring and rubrics are untouched.
                        val examProfile by viewModel.personalisationProfile.collectAsStateWithLifecycle()
                        val examAssemblyInput = remember(examProfile) {
                            ExamSimulationEngine.AssemblyInput.FromSessionState(
                                readingPassages = examRepo.getReadingPassages(examProfile),
                                quizProbes = examRepo.getAllQuizItems(),
                                listeningMissions = examRepo.getAuthenticListeningMissions(examProfile),
                                writingPrompts = examRepo.getWritingPrompts(examProfile),
                                speakingScenarios = examRepo.getGoetheSpeakingScenarios(examProfile),
                                // Official-layout Hören (2 Aufgaben, 25 Items, bundled audio); the
                                // mock rotates by day so recordings do not repeat run to run.
                                hoerenPaper = com.example.data.curriculum.GoetheMockLoader.loadExamHoerenPaper(
                                    appContext, (System.currentTimeMillis() / 86_400_000L).toInt()
                                )
                            )
                        }
                        ExamSimulationScreen(
                            assemblyInput = examAssemblyInput,
                            pillarReadiness = state.pillarReadiness,
                            onRequestWritingFeedback = { promptId, essay, onFeedback ->
                                viewModel.evaluateExamWriting(promptId, essay, onFeedback)
                            },
                            onBack = { popOrGoHome() }
                        )
                    }

                    composable(
                        route = ROUTE_LEGAL
                    ) { entry ->
                        val document = entry.arguments?.getString("document") ?: "privacy"
                        LegalDocumentScreen(
                            documentId = document,
                            onBack = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_PERSONALISATION) {
                        com.example.ui.screens.PersonalisationRoute(
                            viewModel = viewModel,
                            onFinish = { popOrGoHome() },
                            onSkip = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_PLACEMENT) {
                        com.example.ui.screens.PlacementScreen(
                            viewModel = viewModel,
                            onFinished = { navController.popBackStack(ROUTE_HUB, inclusive = false) },
                            onLater = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_CHECKIN) {
                        com.example.ui.screens.PlacementScreen(
                            viewModel = viewModel,
                            checkIn = true,
                            onFinished = { popOrGoHome() },
                            onLater = { popOrGoHome() }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
                        val contentInterests by viewModel.contentInterests.collectAsStateWithLifecycle()
                        val learnerProfile by viewModel.learnerProfile.collectAsStateWithLifecycle()
                        val learnerDataDeletionError by viewModel.learnerDataDeletionError.collectAsStateWithLifecycle()
                        val offlineAssessmentQueue by viewModel.offlineAssessmentQueue.collectAsStateWithLifecycle()
                        val offlineAssessmentQueueError by viewModel.offlineAssessmentQueueError.collectAsStateWithLifecycle()
                        val offlineAssessmentRetrying by viewModel.offlineAssessmentRetrying.collectAsStateWithLifecycle()
                        val audioSpeed by viewModel.audioSpeedBias.collectAsStateWithLifecycle()
                        val feedbackIntensity by viewModel.feedbackIntensity.collectAsStateWithLifecycle()
                        val speakingIntensity by viewModel.speakingIntensity.collectAsStateWithLifecycle()
                        val reviewFrequencyDays by viewModel.reviewFrequencyDays.collectAsStateWithLifecycle()
                        val preferredFormats by viewModel.preferredFormats.collectAsStateWithLifecycle()
                        val saveRecordingsLocally by viewModel.saveRecordingsLocally.collectAsStateWithLifecycle()
                        val voiceRecordingConsent by viewModel.voiceRecordingConsent.collectAsStateWithLifecycle()
                        val remindersEnabled by viewModel.remindersEnabled.collectAsStateWithLifecycle()
                        val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
                        val quietHoursStart by viewModel.quietHoursStart.collectAsStateWithLifecycle()
                        val quietHoursEnd by viewModel.quietHoursEnd.collectAsStateWithLifecycle()
                        // 7 Dec 2026 (M3): honest FSRS personaliser status; re-read whenever Profil opens.
                        val fsrsStatus by viewModel.fsrsStatus.collectAsStateWithLifecycle()
                        val targetRetention by viewModel.targetRetention.collectAsStateWithLifecycle()
                        // 7 Dec 2026: local profile + Sicherung (docs/design/backup-format.md).
                        val localProfile by viewModel.backup.profile.collectAsStateWithLifecycle()
                        val backupState by viewModel.backup.state.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { viewModel.refreshFsrsStatus() }
                        val storyAppContext = LocalContext.current.applicationContext
                        val storyRepo = remember { com.example.data.curriculum.C1CurriculumRepository.getInstance(storyAppContext) }
                        Column(modifier = Modifier.fillMaxSize()) {
                            // (Profil, 29 Nov 2026 — device feedback.) The
                            // back control was a bare centred word
                            // (DsGhostAction is text-only). DsBackAction is
                            // the converged pattern: the Entdecken lane's
                            // study-card chevron + label, as one shared
                            // component with one touch target (see
                            // DesignSystem.kt). testTag kept.
                            DsBackAction(
                                text = "Zurück",
                                onClick = { popOrGoHome() },
                                testTag = "profile_back_btn"
                            )
                            ProfileScreen(
                                dailyGoalMinutes = state.dailyGoalMinutes,
                                selectedTrack = state.selectedContextTrack,
                                isAutoRotateTrack = state.isAutoRotateTrack,
                                selectedInterests = contentInterests,
                                learnerProfile = learnerProfile,
                                learnerDataDeletionError = learnerDataDeletionError,
                                pendingOfflineAssessmentCount = offlineAssessmentQueue.size,
                                offlineAssessmentQueueError = offlineAssessmentQueueError,
                                isRetryingOfflineAssessments = offlineAssessmentRetrying,
                                onSelectGoal = viewModel::setDailyGoal,
                                onSelectTrack = viewModel::selectContextTrack,
                                trackScenes = remember(state.selectedContextTrack) {
                                    storyRepo.getTrackRoleplayScenarios(state.selectedContextTrack)
                                        .filter { it.dialogueLines.isNotEmpty() }
                                        .map { it.id to it.sceneTitleDe.ifBlank { it.interlocutorName } }
                                },
                                onOpenStory = { id -> openRoomDetail(storyRoute(id)) },
                                onOpenLibraryArea = { area ->
                                    // Bug-scan fix E-P1-5 (29 Nov 2026): navigating to
                                    // ROUTE_PROFILE from the profile screen was a
                                    // launchSingleTop no-op. Wortschatz opens the
                                    // saved-words library (Lesesaal), Wiederholung
                                    // opens the due reviews (Üben). Audit M1
                                    // (3 Dec 2026, Instinct, lane I): Wortschatz now
                                    // opens Vokabelkarten, the single saved-words
                                    // training home (routing confirmed with lane M);
                                    // Lesesaal stays for reading.
                                    when (area) {
                                        "Wortschatz" -> openSubScreen(ROUTE_FLASHCARDS)
                                        "Wiederholung" -> openSubScreen(ROUTE_UBEN)
                                        "Lesezeichen" -> openSubScreen(ROUTE_EXPLORE)
                                        else -> openSubScreen(ROUTE_EXPLORE)
                                    }
                                },
                                onOpenProgress = { openSubScreen(ROUTE_FORTSCHRITT) },
                                onToggleInterest = viewModel::toggleContentInterest,
                                onSaveLearnerProfile = viewModel::saveLearnerProfile,
                                onRetryOfflineAssessments = viewModel::retryOfflineAssessments,
                                onDeleteAllLearnerData = viewModel::deleteAllLearnerData,
                                fsrsStatus = fsrsStatus,
                                onResetFsrs = viewModel::resetFsrsWeights,
                                targetRetention = targetRetention,
                                onTargetRetentionChange = viewModel::setTargetRetention,
                                onAllowFsrsFitting = viewModel::allowFsrsFitting,
                                savedWords = savedWords,
                                onReviewSavedWord = viewModel::reviewSavedWord,
                                onRemoveSavedWord = viewModel::removeSavedWord,
                                audioSpeed = audioSpeed,
                                onSelectAudioSpeed = viewModel::setCommanderAudioSpeed,
                                feedbackIntensity = feedbackIntensity,
                                onSelectFeedbackIntensity = viewModel::setFeedbackIntensity,
                                speakingIntensity = speakingIntensity,
                                onSelectSpeakingIntensity = viewModel::setSpeakingIntensity,
                                reviewFrequencyDays = reviewFrequencyDays,
                                onSelectReviewFrequencyDays = viewModel::setReviewFrequencyDays,
                                preferredFormats = preferredFormats,
                                onTogglePreferredFormat = viewModel::togglePreferredFormat,
                                saveRecordingsLocally = saveRecordingsLocally,
                                onToggleSaveRecordingsLocally = viewModel::setSaveRecordingsLocally,
                                voiceRecordingConsent = voiceRecordingConsent,
                                onToggleVoiceRecordingConsent = viewModel::setVoiceRecordingConsent,
                                remindersEnabled = remindersEnabled,
                                onToggleRemindersEnabled = viewModel::setRemindersEnabled,
                                reminderHour = reminderHour,
                                onSelectReminderHour = viewModel::setReminderHour,
                                quietHoursStart = quietHoursStart,
                                quietHoursEnd = quietHoursEnd,
                                onSetQuietHours = viewModel::setQuietHours,
                                onOpenLegal = { doc -> openRoomDetail(legalRoute(doc)) },
                                onOpenMix = { openRoomDetail(ROUTE_PERSONALISATION) },
                                localProfile = localProfile,
                                backupState = backupState,
                                backupActions = viewModel.backup.actions,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                }
                }
            }
            }
        }
    }
    }
}

// The shared backdrop is opt-in. Reading, settings, legal and other content do not inherit a photo by default.
private val editorialRoomToolEntries = setOf(ROUTE_LESEN_UEBUNG, ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_MEINE_QUELLEN,
    ROUTE_LESETEXTE, ROUTE_HOERBUCH)

private fun editorialCityRoom(route: String?): com.example.ui.screens.EditorialCityRoom =
    when (route) {
        ROUTE_ALLTAGSDEUTSCH -> com.example.ui.screens.EditorialCityRoom.EVERYDAY_STREET
        ROUTE_LEBENSTAGE -> com.example.ui.screens.EditorialCityRoom.EVERYDAY_DAY
        ROUTE_PLACEMENT, ROUTE_CHECKIN -> com.example.ui.screens.EditorialCityRoom.CHECK_IN_ROOM
        ROUTE_STORY, ROUTE_SOURCE_STORY -> com.example.ui.screens.EditorialCityRoom.STORY_STAGE
        ROUTE_PROFILE, ROUTE_LEGAL -> com.example.ui.screens.EditorialCityRoom.PROFILE
        ROUTE_LESESAAL, ROUTE_LESETEXTE, ROUTE_MEINE_QUELLEN -> com.example.ui.screens.EditorialCityRoom.READING_ROOM
        ROUTE_HOERBUCH -> com.example.ui.screens.EditorialCityRoom.AUDIOBOOK_ROOM
        ROUTE_FLASHCARDS -> com.example.ui.screens.EditorialCityRoom.VOCABULARY_ATLAS
        ROUTE_LISTENING -> com.example.ui.screens.EditorialCityRoom.LISTENING_WORKSHOP
        ROUTE_WRITING -> com.example.ui.screens.EditorialCityRoom.WRITING_WORKSHOP
        ROUTE_NACHSPRECHEN -> com.example.ui.screens.EditorialCityRoom.SHADOW_STUDIO
        ROUTE_STUDIO_RETELL -> com.example.ui.screens.EditorialCityRoom.RETELL_STUDIO
        ROUTE_VIDEO_CATALOGUE -> com.example.ui.screens.EditorialCityRoom.VIDEO_GALLERY
        ROUTE_ROADMAP -> com.example.ui.screens.EditorialCityRoom.CURRICULUM_PASSAGE
        ROUTE_SCHNELL_HOEREN -> com.example.ui.screens.EditorialCityRoom.TEMPO_HALL
        ROUTE_PERSONALISATION -> com.example.ui.screens.EditorialCityRoom.FIRST_LENS
        ROUTE_COACH, ROUTE_DEBRIEF -> com.example.ui.screens.EditorialCityRoom.COACH_ROOM
        ROUTE_AI_TRAINING -> com.example.ui.screens.EditorialCityRoom.COACH_WORKBENCH
        ROUTE_FORTSCHRITT -> com.example.ui.screens.EditorialCityRoom.PROGRESS_ATLAS
        ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC, ROUTE_GRAMMATIK_BIBLIOTHEK -> com.example.ui.screens.EditorialCityRoom.PROGRESS_GRAMMAR
        else -> if (route in regularProgressWorkshopRoutes) com.example.ui.screens.EditorialCityRoom.PROGRESS_WORKBENCH
        else when (dockRouteFor(route)) {
            ROUTE_EXPLORE -> com.example.ui.screens.EditorialCityRoom.DISCOVER
            ROUTE_STUDIO -> com.example.ui.screens.EditorialCityRoom.STUDIO
            ROUTE_BIBLIOTHEK -> com.example.ui.screens.EditorialCityRoom.ARCHIVE
            else -> com.example.ui.screens.EditorialCityRoom.TODAY
        }
    }

/** True when an immersive flow owns the viewport and primary navigation must not overlay it. */
internal fun shouldHidePrimaryNavigation(route: String?, articleReaderActive: Boolean): Boolean =
    (articleReaderActive && (route == ROUTE_EXPLORE || route == ROUTE_BIBLIOTHEK)) ||
        route?.startsWith("session") == true ||
        route == ROUTE_EXAM ||
        route == ROUTE_PLACEMENT ||
        route == ROUTE_CHECKIN ||
        route == ROUTE_PERSONALISATION ||
        route == ROUTE_DEBRIEF ||
        route?.startsWith("story/") == true ||
        route == ROUTE_LESESAAL ||
        route == ROUTE_LESEN_UEBUNG ||
        route == ROUTE_LISTENING ||
        route == ROUTE_WRITING ||
        route == ROUTE_FLASHCARDS ||
        route == ROUTE_STUDIO_RETELL ||
        route == ROUTE_NACHSPRECHEN ||
        route == ROUTE_ALLTAGSDEUTSCH ||
        route == ROUTE_LEBENSTAGE ||
        route == ROUTE_SCHREIBEN_AUFGABEN ||
        route == ROUTE_SPEAK ||
        route == ROUTE_UBEN
