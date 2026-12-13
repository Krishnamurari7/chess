package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chess.content.PuzzleRepository
import com.example.core.AppStrings
import com.example.core.SoundHapticManager
import com.example.data.local.AppDatabase
import com.example.data.local.LocalChessRepository
import com.example.data.local.SettingsDataStore
import com.example.data.remote.ChessFirestoreRepository
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOutUser
import com.example.ui.screens.ChessGameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LessonsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ChessArenaTheme
import com.example.ui.viewmodel.ChessAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChessArenaRootApp()
        }
    }
}

private enum class MainTab(
    val labelKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Filled.Home, Icons.Outlined.Home),
    PLAY("nav_play", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    PUZZLES("nav_puzzles", Icons.Filled.Extension, Icons.Outlined.Extension),
    LEADERBOARD("nav_leaderboard", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard),
    PROFILE("nav_profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private enum class FullScreenOverlay {
    NONE,
    LESSONS,
    SETTINGS
}

@Composable
fun ChessArenaRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    // Keyed ViewModel factory resolving named firestore_database_id cleanly at DI boundary
    val viewModel: ChessAppViewModel = viewModel(
        key = "chess_arena_main_vm",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val roomDb = AppDatabase.getInstance(app)
                ChessAppViewModel(
                    localRepo = LocalChessRepository(roomDb),
                    settingsStore = SettingsDataStore(app),
                    firestoreRepo = ChessFirestoreRepository(firestore),
                    soundManager = SoundHapticManager(app)
                )
            }
        }
    )

    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val completedGames by viewModel.completedGames.collectAsStateWithLifecycle()
    val latestUnfinished by viewModel.latestUnfinishedGame.collectAsStateWithLifecycle()
    val puzzleProgress by viewModel.puzzleProgress.collectAsStateWithLifecycle()
    val lessonProgress by viewModel.lessonProgress.collectAsStateWithLifecycle()
    val unlockedAchievements by viewModel.unlockedAchievements.collectAsStateWithLifecycle()
    val activeGame by viewModel.activeGame.collectAsStateWithLifecycle()
    val puzzleSession by viewModel.puzzleSession.collectAsStateWithLifecycle()
    val lessonSession by viewModel.lessonSession.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeOnlineGames by viewModel.activeOnlineGames.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    // Silent auto-sign-in attempt on startup
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Bind reactive Firebase auth user changes cleanly to cloud listeners
    LaunchedEffect(authUser?.uid) {
        viewModel.onAuthUserChanged(authUser)
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var playHubInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var puzzleAutoOpenTrigger by rememberSaveable { mutableIntStateOf(0) }
    var overlay by rememberSaveable { mutableStateOf(FullScreenOverlay.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    ChessArenaTheme(darkTheme = settings.darkTheme) {
        when {
            showSplash || !settingsLoaded -> {
                SplashScreen(onFinished = { showSplash = false })
            }

            !settings.onboardingCompleted -> {
                OnboardingScreen(
                    language = settings.language,
                    onContinueAsGuest = { viewModel.completeOnboarding() },
                    onSignedInWithGoogle = { viewModel.completeOnboarding() },
                    onAuthError = { err -> viewModel.showBanner(err) }
                )
            }

            activeGame != null -> {
                ChessGameScreen(
                    game = activeGame!!,
                    settings = settings,
                    currentUid = authUser?.uid,
                    onMove = { from, to, promo -> viewModel.submitPlayerMove(from, to, promo) },
                    onUndo = { viewModel.undoLocalMove() },
                    onHint = { viewModel.requestComputerHint() },
                    onFlip = { viewModel.toggleBoardFlip() },
                    onOfferDraw = { viewModel.offerOrAcceptDraw() },
                    onDeclineDraw = { viewModel.declineOnlineDraw() },
                    onResign = { viewModel.resignGame() },
                    onRematch = { viewModel.rematchLocalGame() },
                    onReplayStep = { step -> viewModel.setReplayStep(step) },
                    onExit = { viewModel.leaveActiveGame() },
                    onShowMessage = { msg -> viewModel.showBanner(msg) }
                )
            }

            overlay == FullScreenOverlay.LESSONS -> {
                LessonsScreen(
                    settings = settings,
                    lessonSession = lessonSession,
                    completedLessons = lessonProgress,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onSelectLesson = { viewModel.openLesson(it) },
                    onLessonMove = { from, to, promo -> viewModel.submitLessonMove(from, to, promo) },
                    onResetLesson = { viewModel.openLesson(lessonSession.lesson) },
                    onExit = { overlay = FullScreenOverlay.NONE }
                )
            }

            overlay == FullScreenOverlay.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    isSignedIn = authUser != null,
                    onDarkThemeChange = { viewModel.setDarkTheme(it) },
                    onBoardThemeChange = { viewModel.setBoardTheme(it) },
                    onPieceStyleChange = { viewModel.setPieceStyle(it) },
                    onSoundChange = { viewModel.setSoundEnabled(it) },
                    onHapticsChange = { viewModel.setHapticsEnabled(it) },
                    onLegalMovesChange = { viewModel.setShowLegalMoves(it) },
                    onCoordinatesChange = { viewModel.setShowCoordinates(it) },
                    onAnimationsChange = { viewModel.setAnimationsEnabled(it) },
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onNotificationsChange = { viewModel.setNotificationsEnabled(it) },
                    onDeleteAccount = {
                        viewModel.deleteAccount {
                            if (authUser != null) {
                                signOutUser(credentialManager, scope) {
                                    viewModel.showBanner("Account and data deleted.")
                                }
                            } else {
                                viewModel.showBanner("Local data cleared.")
                            }
                            overlay = FullScreenOverlay.NONE
                        }
                    },
                    onBack = { overlay = FullScreenOverlay.NONE }
                )
            }

            else -> {
                BackHandler(enabled = currentTab != MainTab.HOME) {
                    currentTab = MainTab.HOME
                }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 680.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useNavRail) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = AppStrings.get(tab.labelKey, settings.language)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = AppStrings.get(tab.labelKey, settings.language),
                                                        maxLines = 1
                                                    )
                                                },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = AppStrings.get(tab.labelKey, settings.language)
                                                )
                                            },
                                            label = {
                                                Text(AppStrings.get(tab.labelKey, settings.language))
                                            }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
                                        language = settings.language,
                                        guestName = settings.guestName,
                                        userProfile = userProfile,
                                        isSignedIn = authUser != null,
                                        latestUnfinishedGame = latestUnfinished,
                                        recentGames = completedGames,
                                        unlockedAchievementCount = unlockedAchievements.size,
                                        solvedPuzzleCount = puzzleProgress.count { it.solved },
                                        onOpenPlayOnline = {
                                            playHubInitialTab = 2
                                            currentTab = MainTab.PLAY
                                        },
                                        onOpenPlayComputer = {
                                            playHubInitialTab = 0
                                            currentTab = MainTab.PLAY
                                        },
                                        onOpenPlayFriend = {
                                            playHubInitialTab = 2
                                            currentTab = MainTab.PLAY
                                        },
                                        onOpenOffline2P = {
                                            playHubInitialTab = 1
                                            currentTab = MainTab.PLAY
                                        },
                                        onOpenDailyPuzzle = {
                                            viewModel.openPuzzle(PuzzleRepository.getDailyPuzzle())
                                            puzzleAutoOpenTrigger++
                                            currentTab = MainTab.PUZZLES
                                        },
                                        onOpenLessons = { overlay = FullScreenOverlay.LESSONS },
                                        onOpenLeaderboard = { currentTab = MainTab.LEADERBOARD },
                                        onOpenAchievements = { currentTab = MainTab.PROFILE },
                                        onOpenSettings = { overlay = FullScreenOverlay.SETTINGS },
                                        onResumeGame = { viewModel.resumeLocalGame(it) },
                                        onReplayGame = { viewModel.resumeLocalGame(it) }
                                    )

                                    MainTab.PLAY -> PlayHubScreen(
                                        initialTab = playHubInitialTab,
                                        isSignedIn = authUser != null,
                                        activeOnlineGames = activeOnlineGames,
                                        onStartComputer = { col, diff, tc, fen ->
                                            viewModel.startComputerGame(col, diff, tc, fen)
                                        },
                                        onStartOffline2P = { w, b, tc, autoFlip, fen ->
                                            viewModel.startOfflineTwoPlayerGame(w, b, tc, autoFlip, fen)
                                        },
                                        onQuickMatchOnline = { tc ->
                                            viewModel.startQuickMatchOnline(tc) {}
                                        },
                                        onCreatePrivateRoom = { tc ->
                                            viewModel.createPrivateOnlineRoom(tc) {}
                                        },
                                        onJoinPrivateRoom = { code ->
                                            viewModel.joinPrivateOnlineRoom(code) {}
                                        },
                                        onResumeOnlineGame = { dto ->
                                            viewModel.resumeOnlineGame(dto) {}
                                        },
                                        onImportPgnReplay = { pgn ->
                                            viewModel.openPgnReplay(pgn)
                                        },
                                        onAuthSuccess = { viewModel.showBanner("Signed in with Google!") },
                                        onAuthError = { viewModel.showBanner(it) }
                                    )

                                    MainTab.PUZZLES -> PuzzlesScreen(
                                        settings = settings,
                                        puzzleSession = puzzleSession,
                                        progressList = puzzleProgress,
                                        autoOpenTrigger = puzzleAutoOpenTrigger,
                                        onSelectPuzzle = { viewModel.openPuzzle(it) },
                                        onPuzzleMove = { from, to, promo -> viewModel.submitPuzzleMove(from, to, promo) },
                                        onHint = { viewModel.showPuzzleHint() },
                                        onRetry = { viewModel.openPuzzle(puzzleSession.puzzle) },
                                        onNextPuzzle = { viewModel.nextPuzzle() }
                                    )

                                    MainTab.LEADERBOARD -> LeaderboardScreen(
                                        isSignedIn = authUser != null,
                                        currentUid = authUser?.uid,
                                        state = leaderboardState,
                                        onSelectCategory = { viewModel.loadLeaderboard(it) },
                                        onRefresh = { viewModel.loadLeaderboard(leaderboardState.category) },
                                        onLoadMore = { viewModel.loadMoreLeaderboard() },
                                        onAuthSuccess = { viewModel.showBanner("Signed in! Loading rankings…") },
                                        onAuthError = { viewModel.showBanner(it) }
                                    )

                                    MainTab.PROFILE -> ProfileScreen(
                                        settings = settings,
                                        isSignedIn = authUser != null,
                                        userProfile = userProfile,
                                        completedGames = completedGames,
                                        unlockedAchievements = unlockedAchievements,
                                        onUpdateProfile = { u, d, c -> viewModel.updatePlayerProfile(u, d, c) },
                                        onOpenSettings = { overlay = FullScreenOverlay.SETTINGS },
                                        onReplayGame = { viewModel.resumeLocalGame(it) },
                                        onSignOut = {
                                            viewModel.stopCloudListeners()
                                            signOutUser(credentialManager, scope) {
                                                viewModel.showBanner("Signed out. Guest offline play remains active.")
                                            }
                                        },
                                        onAuthSuccess = { viewModel.showBanner("Signed in with Google!") },
                                        onAuthError = { viewModel.showBanner(it) }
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
