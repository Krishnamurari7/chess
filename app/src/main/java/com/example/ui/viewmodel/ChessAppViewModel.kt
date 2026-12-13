package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.content.AchievementCatalog
import com.example.chess.content.ChessLesson
import com.example.chess.content.ChessPuzzle
import com.example.chess.content.LessonRepository
import com.example.chess.content.PuzzleRepository
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessPosition
import com.example.chess.engine.ColorChoice
import com.example.chess.engine.ComputerAiEngine
import com.example.chess.engine.DifficultyLevel
import com.example.chess.engine.GameMode
import com.example.chess.engine.GameStatus
import com.example.chess.engine.INITIAL_FEN
import com.example.chess.engine.MoveRecord
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.RatingCategory
import com.example.chess.engine.Square
import com.example.chess.engine.TimeControl
import com.example.core.AppLanguage
import com.example.core.ChessSoundEffect
import com.example.core.SoundHapticManager
import com.example.data.local.AppSettings
import com.example.data.local.LocalAchievementEntity
import com.example.data.local.LocalChessRepository
import com.example.data.local.LocalGameEntity
import com.example.data.local.LocalLessonProgressEntity
import com.example.data.local.LocalPuzzleProgressEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.ChessFirestoreRepository
import com.example.data.remote.OnlineGameDto
import com.example.data.remote.PublicProfileDto
import com.example.data.remote.UserProfileDto
import com.example.ui.theme.BoardTheme
import com.example.ui.theme.PieceStyle
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

data class ActiveGameState(
    val gameId: String = UUID.randomUUID().toString(),
    val mode: GameMode = GameMode.COMPUTER,
    val startFen: String = INITIAL_FEN,
    val position: ChessPosition = ChessEngine.initialPosition(),
    val moves: List<MoveRecord> = emptyList(),
    val positionHistoryKeys: List<String> = listOf(ChessEngine.initialPosition().repetitionKey()),
    val status: GameStatus = GameStatus.IN_PROGRESS,
    val playerColor: PieceColor = PieceColor.WHITE,
    val whiteName: String = "Player",
    val blackName: String = "Computer",
    val whiteRating: Long = 1200L,
    val blackRating: Long = 1200L,
    val difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
    val timeControl: TimeControl = TimeControl.BLITZ_5_0,
    val whiteTimeMs: Long = TimeControl.BLITZ_5_0.initialTimeMs,
    val blackTimeMs: Long = TimeControl.BLITZ_5_0.initialTimeMs,
    val boardFlipped: Boolean = false,
    val autoFlipOffline: Boolean = false,
    val isComputerThinking: Boolean = false,
    val hintMove: ChessMove? = null,
    val replayIndex: Int? = null, // null = live position, 0..moves.size = replaying
    val isReplayOnly: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis(),
    // Online multiplayer fields
    val onlineGameId: String? = null,
    val onlineRoomCode: String? = null,
    val onlineStatus: String = "ACTIVE", // WAITING, ACTIVE, COMPLETED, ABANDONED
    val onlineVersion: Long = 0L,
    val onlineRated: Boolean = false,
    val drawOfferByUid: String = "",
    val onlineError: String? = null,
    val isSubmittingOnlineMove: Boolean = false,
    val resultRecorded: Boolean = false
)

data class PuzzleSessionState(
    val puzzle: ChessPuzzle = PuzzleRepository.allPuzzles.first(),
    val position: ChessPosition = ChessEngine.parseFen(PuzzleRepository.allPuzzles.first().fen)!!,
    val stepIndex: Int = 0,
    val lastMove: ChessMove? = null,
    val hintSquare: Square? = null,
    val feedbackMessage: String? = null,
    val isWrongAttempt: Boolean = false,
    val isWaitingForReply: Boolean = false,
    val isSolved: Boolean = false
)

data class LessonSessionState(
    val lesson: ChessLesson = LessonRepository.allLessons.first(),
    val position: ChessPosition = ChessEngine.parseFen(LessonRepository.allLessons.first().fen)!!,
    val lastMove: ChessMove? = null,
    val completedNow: Boolean = false,
    val feedbackMessage: String? = null
)

data class LeaderboardUiState(
    val category: RatingCategory = RatingCategory.BLITZ,
    val isLoading: Boolean = false,
    val entries: List<PublicProfileDto> = emptyList(),
    val limit: Long = 20L,
    val error: String? = null
)

class ChessAppViewModel(
    private val localRepo: LocalChessRepository,
    private val settingsStore: SettingsDataStore,
    private val firestoreRepo: ChessFirestoreRepository,
    private val soundManager: SoundHapticManager
) : ViewModel() {

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .catch { emit(AppSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect {
                _settingsLoaded.value = true
            }
        }
    }

    val completedGames: StateFlow<List<LocalGameEntity>> = localRepo.completedGames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestUnfinishedGame: StateFlow<LocalGameEntity?> = localRepo.latestUnfinishedGame
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val puzzleProgress: StateFlow<List<LocalPuzzleProgressEntity>> = localRepo.puzzleProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessonProgress: StateFlow<List<LocalLessonProgressEntity>> = localRepo.lessonProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unlockedAchievements: StateFlow<List<LocalAchievementEntity>> = localRepo.achievements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeGame = MutableStateFlow<ActiveGameState?>(null)
    val activeGame: StateFlow<ActiveGameState?> = _activeGame.asStateFlow()

    private val _puzzleSession = MutableStateFlow(PuzzleSessionState())
    val puzzleSession: StateFlow<PuzzleSessionState> = _puzzleSession.asStateFlow()

    private val _lessonSession = MutableStateFlow(LessonSessionState())
    val lessonSession: StateFlow<LessonSessionState> = _lessonSession.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfileDto?>(null)
    val userProfile: StateFlow<UserProfileDto?> = _userProfile.asStateFlow()

    private val _activeOnlineGames = MutableStateFlow<List<OnlineGameDto>>(emptyList())
    val activeOnlineGames: StateFlow<List<OnlineGameDto>> = _activeOnlineGames.asStateFlow()

    private val _leaderboardState = MutableStateFlow(LeaderboardUiState())
    val leaderboardState: StateFlow<LeaderboardUiState> = _leaderboardState.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private var currentAuthUid: String? = null
    private var profileObserverJob: Job? = null
    private var onlineGamesListJob: Job? = null
    private var onlineMatchObserverJob: Job? = null
    private var engineJob: Job? = null
    private var hintJob: Job? = null
    private var puzzleReplyJob: Job? = null
    private var timerJob: Job? = null

    // ==================== AUTH LIFECYCLE BINDING ====================

    fun onAuthUserChanged(user: FirebaseUser?) {
        if (user == null) {
            stopCloudListeners()
            currentAuthUid = null
            _userProfile.value = null
            _activeOnlineGames.value = emptyList()
            _leaderboardState.update { it.copy(entries = emptyList(), error = null, isLoading = false) }
            return
        }
        if (currentAuthUid == user.uid && profileObserverJob?.isActive == true) return
        stopCloudListeners()
        currentAuthUid = user.uid

        viewModelScope.launch {
            firestoreRepo.ensureUserProfileExists(
                displayName = user.displayName,
                email = user.email,
                avatarUrl = user.photoUrl?.toString()
            )
            startCloudListeners(user.uid)
            loadLeaderboard(_leaderboardState.value.category)
        }
    }

    private fun startCloudListeners(uid: String) {
        profileObserverJob = viewModelScope.launch {
            firestoreRepo.observeUserProfile(uid)
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile stream error: ${(fsErr ?: error).message}")
                }
                .collect { profile ->
                    _userProfile.value = profile
                }
        }

        onlineGamesListJob = viewModelScope.launch {
            firestoreRepo.observeMyActiveOnlineGames(uid)
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Active online games stream error: ${(fsErr ?: error).message}")
                }
                .collect { games ->
                    _activeOnlineGames.value = games
                }
        }
    }

    fun stopCloudListeners() {
        profileObserverJob?.cancel()
        profileObserverJob = null
        onlineGamesListJob?.cancel()
        onlineGamesListJob = null
        onlineMatchObserverJob?.cancel()
        onlineMatchObserverJob = null
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    // ==================== SETTINGS ====================

    fun completeOnboarding() = viewModelScope.launch { settingsStore.setOnboardingCompleted(true) }
    fun setDarkTheme(v: Boolean) = viewModelScope.launch { settingsStore.setDarkTheme(v) }
    fun setBoardTheme(t: BoardTheme) = viewModelScope.launch { settingsStore.setBoardTheme(t) }
    fun setPieceStyle(s: PieceStyle) = viewModelScope.launch { settingsStore.setPieceStyle(s) }
    fun setSoundEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setSoundEnabled(v) }
    fun setHapticsEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setHapticsEnabled(v) }
    fun setShowLegalMoves(v: Boolean) = viewModelScope.launch { settingsStore.setShowLegalMoves(v) }
    fun setShowCoordinates(v: Boolean) = viewModelScope.launch { settingsStore.setShowCoordinates(v) }
    fun setAnimationsEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setAnimationsEnabled(v) }
    fun setLanguage(l: AppLanguage) = viewModelScope.launch { settingsStore.setLanguage(l) }
    fun setNotificationsEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setNotificationsEnabled(v) }

    fun updatePlayerProfile(username: String, displayName: String, country: String?) {
        viewModelScope.launch {
            if (currentAuthUid != null) {
                val res = firestoreRepo.updateProfile(username, displayName, country)
                if (res.isSuccess) showBanner("Profile updated!")
                else showBanner(res.exceptionOrNull()?.message ?: "Could not update profile")
            } else {
                settingsStore.setGuestName(displayName)
                showBanner("Guest name updated!")
            }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            stopCloudListeners()
            if (currentAuthUid != null) {
                firestoreRepo.deleteAccountData()
            }
            localRepo.clearAllLocalData()
            onComplete()
        }
    }

    // ==================== LOCAL GAME LAUNCHERS ====================

    fun startComputerGame(
        colorChoice: ColorChoice,
        difficulty: DifficultyLevel,
        timeControl: TimeControl,
        customFen: String = INITIAL_FEN
    ) {
        cancelEngineAndTimers()
        val chosenColor = when (colorChoice) {
            ColorChoice.WHITE -> PieceColor.WHITE
            ColorChoice.BLACK -> PieceColor.BLACK
            ColorChoice.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
        }
        val pos = ChessEngine.parseFen(customFen) ?: ChessEngine.initialPosition()
        val userName = _userProfile.value?.displayName ?: settings.value.guestName
        val botName = "Engine • ${difficulty.displayName}"

        val state = ActiveGameState(
            gameId = UUID.randomUUID().toString(),
            mode = GameMode.COMPUTER,
            startFen = pos.toFen(),
            position = pos,
            moves = emptyList(),
            positionHistoryKeys = listOf(pos.repetitionKey()),
            status = ChessEngine.evaluateGameStatus(pos),
            playerColor = chosenColor,
            whiteName = if (chosenColor == PieceColor.WHITE) userName else botName,
            blackName = if (chosenColor == PieceColor.BLACK) userName else botName,
            difficulty = difficulty,
            timeControl = timeControl,
            whiteTimeMs = timeControl.initialTimeMs,
            blackTimeMs = timeControl.initialTimeMs,
            boardFlipped = chosenColor == PieceColor.BLACK
        )
        _activeGame.value = state
        startClockTicker()
        saveLocalGameSnapshot(state)

        if (!state.status.isGameOver && state.position.turn != state.playerColor) {
            triggerComputerMove()
        }
    }

    fun startOfflineTwoPlayerGame(
        whitePlayerName: String,
        blackPlayerName: String,
        timeControl: TimeControl,
        autoFlip: Boolean,
        customFen: String = INITIAL_FEN
    ) {
        cancelEngineAndTimers()
        val pos = ChessEngine.parseFen(customFen) ?: ChessEngine.initialPosition()
        val state = ActiveGameState(
            gameId = UUID.randomUUID().toString(),
            mode = GameMode.OFFLINE_2P,
            startFen = pos.toFen(),
            position = pos,
            moves = emptyList(),
            positionHistoryKeys = listOf(pos.repetitionKey()),
            status = ChessEngine.evaluateGameStatus(pos),
            playerColor = PieceColor.WHITE,
            whiteName = whitePlayerName.trim().ifBlank { "White Player" },
            blackName = blackPlayerName.trim().ifBlank { "Black Player" },
            timeControl = timeControl,
            whiteTimeMs = timeControl.initialTimeMs,
            blackTimeMs = timeControl.initialTimeMs,
            boardFlipped = false,
            autoFlipOffline = autoFlip
        )
        _activeGame.value = state
        startClockTicker()
        saveLocalGameSnapshot(state)
    }

    fun resumeLocalGame(entity: LocalGameEntity) {
        cancelEngineAndTimers()
        val startFen = ChessEngine.extractStartFenFromPgn(entity.pgn)
        val startPos = ChessEngine.parseFen(startFen) ?: ChessEngine.initialPosition()
        val parsed = ChessEngine.importPgn(entity.pgn)
        val moves = parsed?.second ?: emptyList()
        val pos = parsed?.first ?: ChessEngine.parseFen(entity.finalFen) ?: startPos
        val mode = GameMode.fromKey(entity.mode)
        val tc = TimeControl.fromKey(entity.timeControlKey)
        val diff = DifficultyLevel.fromKey(entity.difficultyKey)
        val playerCol = if (entity.playerColor == "BLACK") PieceColor.BLACK else PieceColor.WHITE

        val historyKeys = mutableListOf(startPos.repetitionKey())
        moves.forEach { rec ->
            ChessEngine.parseFen(rec.fenAfter)?.let { historyKeys.add(it.repetitionKey()) }
        }

        val status = if (entity.finished) {
            when (entity.result) {
                "WIN" -> if (playerCol == PieceColor.WHITE) GameStatus.CHECKMATE_WHITE_WINS else GameStatus.CHECKMATE_BLACK_WINS
                "LOSS" -> if (playerCol == PieceColor.WHITE) GameStatus.CHECKMATE_BLACK_WINS else GameStatus.CHECKMATE_WHITE_WINS
                else -> GameStatus.DRAW_AGREEMENT
            }
        } else {
            ChessEngine.evaluateGameStatus(pos, historyKeys)
        }

        val state = ActiveGameState(
            gameId = entity.id,
            mode = mode,
            startFen = startFen,
            position = pos,
            moves = moves,
            positionHistoryKeys = historyKeys,
            status = status,
            playerColor = playerCol,
            whiteName = entity.whiteName,
            blackName = entity.blackName,
            difficulty = diff,
            timeControl = tc,
            whiteTimeMs = entity.whiteTimeMs,
            blackTimeMs = entity.blackTimeMs,
            boardFlipped = playerCol == PieceColor.BLACK,
            replayIndex = if (entity.finished) moves.size else null,
            isReplayOnly = entity.finished,
            startedAtMillis = entity.createdAtMillis,
            resultRecorded = entity.finished
        )
        _activeGame.value = state
        if (!entity.finished) {
            startClockTicker()
            if (mode == GameMode.COMPUTER && pos.turn != playerCol && !status.isGameOver) {
                triggerComputerMove()
            }
        }
    }

    fun openPgnReplay(pgn: String): Boolean {
        val parsed = ChessEngine.importPgn(pgn) ?: return false
        cancelEngineAndTimers()
        val state = ActiveGameState(
            gameId = UUID.randomUUID().toString(),
            mode = GameMode.OFFLINE_2P,
            position = parsed.first,
            moves = parsed.second,
            status = ChessEngine.evaluateGameStatus(parsed.first),
            whiteName = "Imported White",
            blackName = "Imported Black",
            timeControl = TimeControl.UNLIMITED,
            replayIndex = parsed.second.size,
            isReplayOnly = true,
            resultRecorded = true
        )
        _activeGame.value = state
        return true
    }

    // ==================== ONLINE MULTIPLAYER ====================

    fun startQuickMatchOnline(timeControl: TimeControl, onStarted: () -> Unit) {
        val uid = currentAuthUid ?: run {
            showBanner("Sign in with Google to play online.")
            return
        }
        val profile = _userProfile.value
        val name = profile?.displayName ?: "Arena Player"
        val rating = ratingForCategory(profile, timeControl.category)

        viewModelScope.launch {
            val res = firestoreRepo.findOrCreateQuickMatch(timeControl, name, rating)
            res.onSuccess { game ->
                attachToOnlineGame(game, uid)
                onStarted()
            }.onFailure { err ->
                showBanner(err.message ?: "Could not start online match")
            }
        }
    }

    fun createPrivateOnlineRoom(timeControl: TimeControl, onStarted: () -> Unit) {
        val uid = currentAuthUid ?: run {
            showBanner("Sign in with Google to create a private room.")
            return
        }
        val profile = _userProfile.value
        val name = profile?.displayName ?: "Arena Player"
        val rating = ratingForCategory(profile, timeControl.category)

        viewModelScope.launch {
            val res = firestoreRepo.createOnlineGame(
                timeControl = timeControl,
                openQueue = false,
                rated = false,
                playerName = name,
                playerRating = rating
            )
            res.onSuccess { game ->
                attachToOnlineGame(game, uid)
                onStarted()
            }.onFailure { err ->
                showBanner(err.message ?: "Could not create room")
            }
        }
    }

    fun joinPrivateOnlineRoom(roomCode: String, onStarted: () -> Unit) {
        val uid = currentAuthUid ?: run {
            showBanner("Sign in with Google to join a room.")
            return
        }
        val profile = _userProfile.value
        val name = profile?.displayName ?: "Arena Player"
        val rating = profile?.blitzRating ?: 1200L

        viewModelScope.launch {
            val res = firestoreRepo.joinRoomByCode(roomCode, name, rating)
            res.onSuccess { game ->
                attachToOnlineGame(game, uid)
                onStarted()
            }.onFailure { err ->
                showBanner(err.message ?: "Could not join room")
            }
        }
    }

    fun resumeOnlineGame(dto: OnlineGameDto, onStarted: () -> Unit) {
        val uid = currentAuthUid ?: return
        attachToOnlineGame(dto, uid)
        onStarted()
    }

    private fun attachToOnlineGame(initialDto: OnlineGameDto, myUid: String) {
        cancelEngineAndTimers()
        onlineMatchObserverJob?.cancel()
        applyOnlineDtoToState(initialDto, myUid)
        startClockTicker()

        onlineMatchObserverJob = viewModelScope.launch {
            firestoreRepo.observeOnlineGame(initialDto.id)
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    _activeGame.update { it?.copy(onlineError = (fsErr ?: error).message) }
                }
                .collect { dto ->
                    if (dto != null) {
                        applyOnlineDtoToState(dto, myUid)
                    }
                }
        }
    }

    private fun applyOnlineDtoToState(dto: OnlineGameDto, myUid: String) {
        val parsedPgn = if (dto.pgn.isNotBlank()) ChessEngine.importPgn(dto.pgn) else null
        val pos = ChessEngine.parseFen(dto.fen) ?: parsedPgn?.first ?: ChessEngine.initialPosition()
        val moves = parsedPgn?.second ?: emptyList()
        val myColor = if (dto.blackPlayerId == myUid) PieceColor.BLACK else PieceColor.WHITE
        val tc = TimeControl.fromKey(dto.timeControlKey)

        // Rebuild complete position history so threefold repetition works accurately in online matches
        val historyKeys = mutableListOf(ChessEngine.initialPosition().repetitionKey())
        moves.forEach { rec ->
            ChessEngine.parseFen(rec.fenAfter)?.let { historyKeys.add(it.repetitionKey()) }
        }
        if (moves.isEmpty() && pos.repetitionKey() != historyKeys.first()) {
            historyKeys.add(pos.repetitionKey())
        }

        val status = when (dto.status) {
            "COMPLETED" -> when {
                dto.winner == "WHITE" && dto.termination == "RESIGNATION" -> GameStatus.RESIGNATION_WHITE_WINS
                dto.winner == "BLACK" && dto.termination == "RESIGNATION" -> GameStatus.RESIGNATION_BLACK_WINS
                dto.winner == "WHITE" && dto.termination == "TIMEOUT" -> GameStatus.TIMEOUT_WHITE_WINS
                dto.winner == "BLACK" && dto.termination == "TIMEOUT" -> GameStatus.TIMEOUT_BLACK_WINS
                dto.winner == "WHITE" -> GameStatus.CHECKMATE_WHITE_WINS
                dto.winner == "BLACK" -> GameStatus.CHECKMATE_BLACK_WINS
                dto.termination == "STALEMATE" -> GameStatus.STALEMATE
                dto.termination == "DRAW_THREEFOLD_REPETITION" -> GameStatus.DRAW_THREEFOLD_REPETITION
                dto.termination == "DRAW_FIFTY_MOVE_RULE" -> GameStatus.DRAW_FIFTY_MOVE_RULE
                dto.termination == "DRAW_INSUFFICIENT_MATERIAL" -> GameStatus.DRAW_INSUFFICIENT_MATERIAL
                else -> GameStatus.DRAW_AGREEMENT
            }
            "ABANDONED" -> GameStatus.DRAW_AGREEMENT
            else -> ChessEngine.evaluateGameStatus(pos, historyKeys)
        }

        val prev = _activeGame.value
        val sameGame = prev?.onlineGameId == dto.id
        val alreadyRecorded = sameGame && prev.resultRecorded
        val prevMoveCount = prev?.moves?.size ?: 0
        if (sameGame && moves.size > prevMoveCount) {
            val s = settings.value
            val inCheck = ChessEngine.isInCheck(pos, pos.turn)
            soundManager.playFeedback(
                if (inCheck) ChessSoundEffect.CHECK else ChessSoundEffect.MOVE,
                s.soundEnabled,
                s.hapticsEnabled
            )
        }

        val preservedStartMs = if (sameGame) prev.startedAtMillis else (dto.createdAt?.toDate()?.time ?: System.currentTimeMillis())

        val newState = ActiveGameState(
            gameId = dto.id,
            mode = GameMode.ONLINE,
            position = pos,
            moves = moves,
            positionHistoryKeys = historyKeys,
            status = status,
            playerColor = myColor,
            whiteName = dto.whiteName.ifBlank { "White" },
            blackName = dto.blackName.ifBlank { if (dto.status == "WAITING") "Waiting…" else "Black" },
            whiteRating = dto.whiteRating,
            blackRating = dto.blackRating,
            timeControl = tc,
            whiteTimeMs = dto.whiteTimeMs,
            blackTimeMs = dto.blackTimeMs,
            boardFlipped = if (sameGame) prev.boardFlipped else (myColor == PieceColor.BLACK),
            startedAtMillis = preservedStartMs,
            onlineGameId = dto.id,
            onlineRoomCode = dto.roomCode,
            onlineStatus = dto.status,
            onlineVersion = dto.version,
            onlineRated = dto.rated,
            drawOfferByUid = dto.drawOfferBy,
            onlineError = null,
            isSubmittingOnlineMove = false,
            resultRecorded = alreadyRecorded
        )
        _activeGame.value = newState

        if (dto.status == "COMPLETED" && !alreadyRecorded) {
            finalizeAndRecordGame(newState)
        }
    }

    // ==================== GAMEPLAY ACTIONS ====================

    fun submitPlayerMove(from: Square, to: Square, promotion: PieceType? = null) {
        val current = _activeGame.value ?: return
        if (current.isReplayOnly || current.replayIndex != null) return
        if (current.status.isGameOver) return
        if (current.mode == GameMode.COMPUTER && (current.isComputerThinking || current.position.turn != current.playerColor)) return
        if (current.mode == GameMode.ONLINE) {
            if (current.isSubmittingOnlineMove || current.onlineStatus != "ACTIVE" || current.position.turn != current.playerColor) return
        }

        hintJob?.cancel()
        val resultPair = ChessEngine.makeMove(current.position, from, to, promotion) ?: return
        val (nextPos, record) = resultPair
        applyMoveToActiveGame(current, nextPos, record)
    }

    private fun applyMoveToActiveGame(
        current: ActiveGameState,
        nextPos: ChessPosition,
        record: MoveRecord
    ) {
        val nextMoves = current.moves + record
        val nextHistory = current.positionHistoryKeys + nextPos.repetitionKey()
        val nextStatus = ChessEngine.evaluateGameStatus(nextPos, nextHistory)

        // Apply increment to mover's clock (clamped to valid Firestore range)
        val nextWhiteMs = if (current.position.turn == PieceColor.WHITE && current.timeControl.isTimed) {
            (current.whiteTimeMs + current.timeControl.incrementMs).coerceIn(0L, 7_200_000L)
        } else current.whiteTimeMs
        val nextBlackMs = if (current.position.turn == PieceColor.BLACK && current.timeControl.isTimed) {
            (current.blackTimeMs + current.timeControl.incrementMs).coerceIn(0L, 7_200_000L)
        } else current.blackTimeMs

        val nextFlipped = if (current.mode == GameMode.OFFLINE_2P && current.autoFlipOffline) {
            nextPos.turn == PieceColor.BLACK
        } else current.boardFlipped

        val s = settings.value
        val soundEffect = when {
            nextStatus.isGameOver -> ChessSoundEffect.GAME_OVER
            ChessEngine.isInCheck(nextPos, nextPos.turn) -> ChessSoundEffect.CHECK
            record.move.capturedPiece != null || record.move.isEnPassant -> ChessSoundEffect.CAPTURE
            else -> ChessSoundEffect.MOVE
        }
        soundManager.playFeedback(soundEffect, s.soundEnabled, s.hapticsEnabled)

        val updated = current.copy(
            position = nextPos,
            moves = nextMoves,
            positionHistoryKeys = nextHistory,
            status = nextStatus,
            whiteTimeMs = nextWhiteMs,
            blackTimeMs = nextBlackMs,
            boardFlipped = nextFlipped,
            hintMove = null,
            isSubmittingOnlineMove = current.mode == GameMode.ONLINE
        )
        _activeGame.value = updated

        if (current.mode == GameMode.ONLINE && current.onlineGameId != null) {
            val pgn = ChessEngine.buildPgn(nextMoves, current.whiteName, current.blackName, nextStatus)
            val newOnlineStatus = if (nextStatus.isGameOver) "COMPLETED" else "ACTIVE"
            val winnerStr = when (nextStatus.winnerColor()) {
                PieceColor.WHITE -> "WHITE"
                PieceColor.BLACK -> "BLACK"
                null -> if (nextStatus.isGameOver) "DRAW" else ""
            }
            viewModelScope.launch {
                val res = firestoreRepo.submitOnlineMove(
                    gameId = current.onlineGameId,
                    expectedVersion = current.onlineVersion,
                    newFen = nextPos.toFen(),
                    newPgn = pgn,
                    nextTurn = nextPos.turn.name,
                    whiteTimeMs = nextWhiteMs,
                    blackTimeMs = nextBlackMs,
                    uci = record.uci,
                    san = record.san,
                    newStatus = newOnlineStatus,
                    winner = winnerStr,
                    termination = nextStatus.name
                )
                res.onFailure { err ->
                    // Roll back optimistic move cleanly so client never desyncs from Firestore
                    _activeGame.update { live ->
                        if (live?.onlineGameId == current.onlineGameId && live.onlineVersion == current.onlineVersion) {
                            current.copy(isSubmittingOnlineMove = false, onlineError = err.message ?: "Move could not be synced.")
                        } else live?.copy(isSubmittingOnlineMove = false)
                    }
                }
            }
            return
        }

        if (nextStatus.isGameOver) {
            finalizeAndRecordGame(updated)
        } else {
            saveLocalGameSnapshot(updated)
            if (updated.mode == GameMode.COMPUTER && updated.position.turn != updated.playerColor) {
                triggerComputerMove()
            }
        }
    }

    private fun triggerComputerMove() {
        engineJob?.cancel()
        val snapshot = _activeGame.value ?: return
        if (snapshot.mode != GameMode.COMPUTER || snapshot.status.isGameOver) return

        _activeGame.update { it?.copy(isComputerThinking = true) }
        engineJob = viewModelScope.launch {
            try {
                // Brief natural delay on fast difficulties so moves feel crisp
                delay(220L)
                val best = ComputerAiEngine.findBestMove(snapshot.position, snapshot.difficulty)
                if (!isActive) return@launch
                val live = _activeGame.value ?: return@launch
                if (live.gameId != snapshot.gameId || live.position.toFen() != snapshot.position.toFen() || live.status.isGameOver) {
                    _activeGame.update { it?.copy(isComputerThinking = false) }
                    return@launch
                }
                if (best != null) {
                    val result = ChessEngine.makeMove(live.position, best.from, best.to, best.promotion)
                    if (result != null) {
                        _activeGame.update { it?.copy(isComputerThinking = false) }
                        applyMoveToActiveGame(live.copy(isComputerThinking = false), result.first, result.second)
                        return@launch
                    }
                }
                _activeGame.update { it?.copy(isComputerThinking = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _activeGame.update { it?.copy(isComputerThinking = false) }
            }
        }
    }

    fun requestComputerHint() {
        val current = _activeGame.value ?: return
        if (current.mode != GameMode.COMPUTER || current.status.isGameOver || current.isComputerThinking) return
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            val hint = ComputerAiEngine.findBestMove(current.position, DifficultyLevel.HARD, timeLimitMs = 900L)
            if (!isActive) return@launch
            _activeGame.update { state ->
                if (state?.gameId == current.gameId && state.position.toFen() == current.position.toFen()) {
                    state.copy(hintMove = hint)
                } else state
            }
        }
    }

    fun undoLocalMove() {
        val current = _activeGame.value ?: return
        if (current.mode == GameMode.ONLINE || current.isReplayOnly || current.moves.isEmpty()) return
        // If human plays Black vs Computer and only Computer's first move has been played, nothing for human to undo
        if (current.mode == GameMode.COMPUTER && current.playerColor == PieceColor.BLACK && current.moves.size == 1 && current.position.turn == PieceColor.BLACK) {
            return
        }
        engineJob?.cancel()
        hintJob?.cancel()

        val pliesToDrop = if (current.mode == GameMode.COMPUTER) {
            if (current.position.turn == current.playerColor && current.moves.size >= 2) 2 else 1
        } else 1

        val remainingMoves = current.moves.dropLast(pliesToDrop)
        var pos = ChessEngine.parseFen(current.startFen) ?: ChessEngine.initialPosition()
        val historyKeys = mutableListOf(pos.repetitionKey())
        for (rec in remainingMoves) {
            pos = ChessEngine.makeMoveUci(pos, rec.uci)?.first ?: break
            historyKeys.add(pos.repetitionKey())
        }

        val updated = current.copy(
            position = pos,
            moves = remainingMoves,
            positionHistoryKeys = historyKeys,
            status = GameStatus.IN_PROGRESS,
            isComputerThinking = false,
            hintMove = null,
            replayIndex = null
        )
        _activeGame.value = updated
        saveLocalGameSnapshot(updated)

        if (updated.mode == GameMode.COMPUTER && updated.position.turn != updated.playerColor) {
            triggerComputerMove()
        }
    }

    fun toggleBoardFlip() {
        _activeGame.update { it?.copy(boardFlipped = !it.boardFlipped) }
    }

    fun setReplayStep(index: Int?) {
        val current = _activeGame.value ?: return
        val clamped = index?.coerceIn(0, current.moves.size)
        _activeGame.update {
            it?.copy(replayIndex = if (!it.isReplayOnly && clamped == it.moves.size) null else clamped)
        }
    }

    fun offerOrAcceptDraw() {
        val current = _activeGame.value ?: return
        if (current.status.isGameOver) return

        if (current.mode == GameMode.ONLINE && current.onlineGameId != null) {
            val uid = currentAuthUid ?: return
            viewModelScope.launch {
                if (current.drawOfferByUid.isNotEmpty() && current.drawOfferByUid != uid) {
                    // Accept opponent's draw offer
                    firestoreRepo.updateOnlineDrawOrResult(
                        gameId = current.onlineGameId,
                        drawOfferBy = "",
                        status = "COMPLETED",
                        winner = "DRAW",
                        termination = "DRAW_AGREEMENT"
                    )
                } else {
                    firestoreRepo.updateOnlineDrawOrResult(
                        gameId = current.onlineGameId,
                        drawOfferBy = uid,
                        status = "ACTIVE",
                        winner = "",
                        termination = ""
                    )
                    showBanner("Draw offer sent to opponent.")
                }
            }
        } else {
            engineJob?.cancel()
            val finished = current.copy(status = GameStatus.DRAW_AGREEMENT, isComputerThinking = false)
            _activeGame.value = finished
            finalizeAndRecordGame(finished)
        }
    }

    fun declineOnlineDraw() {
        val current = _activeGame.value ?: return
        val onlineId = current.onlineGameId ?: return
        viewModelScope.launch {
            firestoreRepo.updateOnlineDrawOrResult(
                gameId = onlineId,
                drawOfferBy = "",
                status = "ACTIVE",
                winner = "",
                termination = ""
            )
        }
    }

    fun resignGame() {
        val current = _activeGame.value ?: return
        if (current.status.isGameOver) return
        engineJob?.cancel()

        if (current.mode == GameMode.ONLINE && current.onlineGameId != null) {
            viewModelScope.launch {
                if (current.onlineStatus == "WAITING") {
                    firestoreRepo.cancelWaitingRoom(current.onlineGameId)
                    leaveActiveGame()
                } else {
                    val winner = if (current.playerColor == PieceColor.WHITE) "BLACK" else "WHITE"
                    firestoreRepo.updateOnlineDrawOrResult(
                        gameId = current.onlineGameId,
                        drawOfferBy = "",
                        status = "COMPLETED",
                        winner = winner,
                        termination = "RESIGNATION"
                    )
                }
            }
            return
        }

        val loserColor = if (current.mode == GameMode.COMPUTER) current.playerColor else current.position.turn
        val nextStatus = if (loserColor == PieceColor.WHITE) {
            GameStatus.RESIGNATION_BLACK_WINS
        } else {
            GameStatus.RESIGNATION_WHITE_WINS
        }
        val finished = current.copy(status = nextStatus, isComputerThinking = false)
        _activeGame.value = finished
        finalizeAndRecordGame(finished)
    }

    fun rematchLocalGame() {
        val current = _activeGame.value ?: return
        when (current.mode) {
            GameMode.COMPUTER -> {
                val swapped = if (current.playerColor == PieceColor.WHITE) ColorChoice.BLACK else ColorChoice.WHITE
                startComputerGame(swapped, current.difficulty, current.timeControl)
            }
            GameMode.OFFLINE_2P -> {
                startOfflineTwoPlayerGame(current.blackName, current.whiteName, current.timeControl, current.autoFlipOffline)
            }
            GameMode.ONLINE -> {
                startQuickMatchOnline(current.timeControl) {}
            }
        }
    }

    fun leaveActiveGame() {
        cancelEngineAndTimers()
        onlineMatchObserverJob?.cancel()
        onlineMatchObserverJob = null
        _activeGame.value = null
    }

    private fun startClockTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var lastTickAt = System.currentTimeMillis()
            while (isActive) {
                delay(200L)
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTickAt).coerceIn(50L, 1_500L)
                lastTickAt = now

                val current = _activeGame.value ?: continue
                if (!current.timeControl.isTimed || current.status.isGameOver || current.isReplayOnly) continue
                if (current.mode == GameMode.ONLINE && current.onlineStatus != "ACTIVE") continue
                if (current.moves.isEmpty() && current.mode != GameMode.ONLINE) continue

                val nextWhite = if (current.position.turn == PieceColor.WHITE) {
                    (current.whiteTimeMs - elapsed).coerceAtLeast(0L)
                } else current.whiteTimeMs
                val nextBlack = if (current.position.turn == PieceColor.BLACK) {
                    (current.blackTimeMs - elapsed).coerceAtLeast(0L)
                } else current.blackTimeMs

                if (nextWhite == 0L || nextBlack == 0L) {
                    val timeoutStatus = if (nextWhite == 0L) GameStatus.TIMEOUT_BLACK_WINS else GameStatus.TIMEOUT_WHITE_WINS
                    val finished = current.copy(
                        whiteTimeMs = nextWhite,
                        blackTimeMs = nextBlack,
                        status = timeoutStatus,
                        isComputerThinking = false
                    )
                    _activeGame.value = finished
                    if (current.mode == GameMode.ONLINE && current.onlineGameId != null) {
                        firestoreRepo.updateOnlineDrawOrResult(
                            gameId = current.onlineGameId,
                            drawOfferBy = "",
                            status = "COMPLETED",
                            winner = if (nextWhite == 0L) "BLACK" else "WHITE",
                            termination = "TIMEOUT"
                        )
                    } else {
                        finalizeAndRecordGame(finished)
                    }
                } else {
                    _activeGame.update { state ->
                        if (state?.gameId == current.gameId && !state.status.isGameOver) {
                            state.copy(whiteTimeMs = nextWhite, blackTimeMs = nextBlack)
                        } else state
                    }
                }
            }
        }
    }

    private fun cancelEngineAndTimers() {
        engineJob?.cancel()
        engineJob = null
        hintJob?.cancel()
        hintJob = null
        timerJob?.cancel()
        timerJob = null
    }

    private fun saveLocalGameSnapshot(state: ActiveGameState) {
        if (state.isReplayOnly || state.mode == GameMode.ONLINE) return
        viewModelScope.launch {
            val pgn = ChessEngine.buildPgn(state.moves, state.whiteName, state.blackName, state.status, startFen = state.startFen)
            val opponent = if (state.playerColor == PieceColor.WHITE) state.blackName else state.whiteName
            val durationSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).coerceAtLeast(0L)
            localRepo.saveGame(
                LocalGameEntity(
                    id = state.gameId,
                    mode = state.mode.key,
                    whiteName = state.whiteName,
                    blackName = state.blackName,
                    playerColor = state.playerColor.name,
                    opponentName = opponent,
                    result = "IN_PROGRESS",
                    termination = "",
                    timeControlKey = state.timeControl.key,
                    difficultyKey = state.difficulty.key,
                    durationSec = durationSec,
                    moveCount = state.moves.size,
                    pgn = pgn,
                    finalFen = state.position.toFen(),
                    whiteTimeMs = state.whiteTimeMs,
                    blackTimeMs = state.blackTimeMs,
                    finished = false,
                    createdAtMillis = state.startedAtMillis,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun finalizeAndRecordGame(state: ActiveGameState) {
        if (state.resultRecorded) return
        _activeGame.update { if (it?.gameId == state.gameId) it.copy(resultRecorded = true) else it }

        val winnerColor = state.status.winnerColor()
        val resultStr = when {
            winnerColor == null -> "DRAW"
            winnerColor == state.playerColor -> "WIN"
            else -> "LOSS"
        }
        val opponentName = if (state.playerColor == PieceColor.WHITE) state.blackName else state.whiteName
        val opponentRating = if (state.playerColor == PieceColor.WHITE) state.blackRating else state.whiteRating
        val pgn = ChessEngine.buildPgn(state.moves, state.whiteName, state.blackName, state.status, startFen = state.startFen)
        val durationSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).coerceAtLeast(0L)

        viewModelScope.launch {
            localRepo.saveGame(
                LocalGameEntity(
                    id = state.gameId,
                    mode = state.mode.key,
                    whiteName = state.whiteName,
                    blackName = state.blackName,
                    playerColor = state.playerColor.name,
                    opponentName = opponentName,
                    result = resultStr,
                    termination = state.status.displayTitle(),
                    timeControlKey = state.timeControl.key,
                    difficultyKey = if (state.mode == GameMode.COMPUTER) state.difficulty.key else state.mode.displayName,
                    durationSec = durationSec,
                    moveCount = state.moves.size,
                    pgn = pgn,
                    finalFen = state.position.toFen(),
                    whiteTimeMs = state.whiteTimeMs,
                    blackTimeMs = state.blackTimeMs,
                    finished = true,
                    createdAtMillis = state.startedAtMillis,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )

            // Sync to Firestore if signed in
            if (currentAuthUid != null) {
                firestoreRepo.recordCompletedGameAndStats(
                    gameId = state.gameId,
                    opponentName = opponentName,
                    result = resultStr,
                    playerColor = state.playerColor.name,
                    mode = state.mode.key,
                    timeControl = state.timeControl,
                    difficulty = if (state.mode == GameMode.COMPUTER) state.difficulty.displayName else if (state.onlineRated) "Rated" else "Casual",
                    durationSec = durationSec,
                    moveCount = state.moves.size,
                    pgn = pgn,
                    finalFen = state.position.toFen(),
                    applyRatedElo = state.mode == GameMode.ONLINE && state.onlineRated,
                    opponentRating = opponentRating
                )
            }

            evaluateAndUnlockAchievements(
                lastGame = state,
                didWin = resultStr == "WIN",
                didCheckmate = resultStr == "WIN" &&
                    (state.status == GameStatus.CHECKMATE_WHITE_WINS || state.status == GameStatus.CHECKMATE_BLACK_WINS)
            )
        }
    }

    // ==================== PUZZLES ====================

    fun openPuzzle(puzzle: ChessPuzzle) {
        puzzleReplyJob?.cancel()
        val pos = ChessEngine.parseFen(puzzle.fen) ?: ChessEngine.initialPosition()
        _puzzleSession.value = PuzzleSessionState(
            puzzle = puzzle,
            position = pos,
            stepIndex = 0,
            lastMove = null,
            hintSquare = null,
            feedbackMessage = null,
            isWrongAttempt = false,
            isWaitingForReply = false,
            isSolved = false
        )
    }

    fun submitPuzzleMove(from: Square, to: Square, promotion: PieceType? = null) {
        val session = _puzzleSession.value
        if (session.isSolved || session.isWaitingForReply) return
        val expectedUci = session.puzzle.solutionUci.getOrNull(session.stepIndex) ?: return
        val moveResult = ChessEngine.makeMove(session.position, from, to, promotion) ?: return
        val (afterPlayer, record) = moveResult
        val s = settings.value

        val matchesExpected = record.uci.equals(expectedUci, ignoreCase = true) ||
            (expectedUci.length == 4 && record.uci.startsWith(expectedUci, ignoreCase = true))

        if (!matchesExpected) {
            soundManager.playFeedback(ChessSoundEffect.PUZZLE_ERROR, s.soundEnabled, s.hapticsEnabled)
            _puzzleSession.update {
                it.copy(
                    isWrongAttempt = true,
                    feedbackMessage = "Not the best move. Look closely and try again!"
                )
            }
            recordPuzzleProgress(session.puzzle.id, solved = false)
            return
        }

        val nextStep = session.stepIndex + 1
        if (nextStep >= session.puzzle.solutionUci.size) {
            soundManager.playFeedback(ChessSoundEffect.PUZZLE_SUCCESS, s.soundEnabled, s.hapticsEnabled)
            _puzzleSession.update {
                it.copy(
                    position = afterPlayer,
                    stepIndex = nextStep,
                    lastMove = record.move,
                    hintSquare = null,
                    isWrongAttempt = false,
                    isWaitingForReply = false,
                    isSolved = true,
                    feedbackMessage = "Solved! ${session.puzzle.explanation}"
                )
            }
            recordPuzzleProgress(session.puzzle.id, solved = true)
            return
        }

        // Play opponent automatic reply after brief delay
        soundManager.playFeedback(ChessSoundEffect.MOVE, s.soundEnabled, s.hapticsEnabled)
        _puzzleSession.update {
            it.copy(
                position = afterPlayer,
                stepIndex = nextStep,
                lastMove = record.move,
                hintSquare = null,
                isWrongAttempt = false,
                isWaitingForReply = true,
                feedbackMessage = "Great move! Opponent responds…"
            )
        }

        val replyUci = session.puzzle.solutionUci[nextStep]
        puzzleReplyJob?.cancel()
        puzzleReplyJob = viewModelScope.launch {
            delay(380L)
            if (!isActive) return@launch
            val replyResult = ChessEngine.makeMoveUci(afterPlayer, replyUci)
            if (replyResult != null) {
                _puzzleSession.update { cur ->
                    if (cur.puzzle.id == session.puzzle.id) {
                        cur.copy(
                            position = replyResult.first,
                            stepIndex = nextStep + 1,
                            lastMove = replyResult.second.move,
                            isWaitingForReply = false,
                            feedbackMessage = "Find the winning follow-up!"
                        )
                    } else cur
                }
            }
        }
    }

    fun showPuzzleHint() {
        val session = _puzzleSession.value
        val expectedUci = session.puzzle.solutionUci.getOrNull(session.stepIndex) ?: return
        val hintSq = Square.fromAlgebraic(expectedUci.substring(0, 2))
        _puzzleSession.update {
            it.copy(hintSquare = hintSq, feedbackMessage = "Hint: ${session.puzzle.hintText}")
        }
    }

    fun nextPuzzle() {
        val list = PuzzleRepository.allPuzzles
        val curIdx = list.indexOfFirst { it.id == _puzzleSession.value.puzzle.id }
        val next = list[(curIdx + 1) % list.size]
        openPuzzle(next)
    }

    private fun recordPuzzleProgress(puzzleId: String, solved: Boolean) {
        viewModelScope.launch {
            val prev = puzzleProgress.value.firstOrNull { it.puzzleId == puzzleId }
            val finalSolved = solved || (prev?.solved == true)
            val attempts = (prev?.attempts ?: 0) + 1
            localRepo.recordPuzzleAttempt(puzzleId, finalSolved, prev?.attempts ?: 0)
            if (currentAuthUid != null) {
                firestoreRepo.syncPuzzleProgress(puzzleId, finalSolved, attempts)
            }
            if (finalSolved) {
                val solvedCount = puzzleProgress.value.count { it.solved } + if (prev?.solved == true) 0 else 1
                if (solvedCount >= 10) {
                    unlockRealAchievement(AchievementCatalog.PUZZLE_MASTER)
                }
            }
        }
    }

    // ==================== LESSONS ====================

    fun openLesson(lesson: ChessLesson) {
        val pos = ChessEngine.parseFen(lesson.fen) ?: ChessEngine.initialPosition()
        _lessonSession.value = LessonSessionState(
            lesson = lesson,
            position = pos,
            lastMove = null,
            completedNow = false,
            feedbackMessage = null
        )
    }

    fun submitLessonMove(from: Square, to: Square, promotion: PieceType? = null) {
        val session = _lessonSession.value
        if (session.completedNow) return
        val res = ChessEngine.makeMove(session.position, from, to, promotion) ?: return
        val s = settings.value
        val accepted = session.lesson.acceptedMovesUci.any { uci ->
            res.second.uci.equals(uci, ignoreCase = true)
        }
        if (accepted) {
            soundManager.playFeedback(ChessSoundEffect.PUZZLE_SUCCESS, s.soundEnabled, s.hapticsEnabled)
            _lessonSession.update {
                it.copy(
                    position = res.first,
                    lastMove = res.second.move,
                    completedNow = true,
                    feedbackMessage = "Excellent! Lesson completed."
                )
            }
            viewModelScope.launch {
                localRepo.markLessonCompleted(session.lesson.id)
                val completedIds = lessonProgress.value.filter { it.completed }.map { it.lessonId }.toSet() + session.lesson.id
                if (completedIds.size >= LessonRepository.allLessons.size) {
                    unlockRealAchievement(AchievementCatalog.COMPLETE_ALL_LESSONS)
                }
            }
        } else {
            soundManager.playFeedback(ChessSoundEffect.PUZZLE_ERROR, s.soundEnabled, s.hapticsEnabled)
            _lessonSession.update {
                it.copy(feedbackMessage = "Try the target move described in the lesson prompt!")
            }
        }
    }

    // ==================== LEADERBOARD ====================

    fun loadLeaderboard(category: RatingCategory, limit: Long = _leaderboardState.value.limit) {
        if (currentAuthUid == null) return
        _leaderboardState.update { it.copy(category = category, isLoading = true, error = null, limit = limit) }
        viewModelScope.launch {
            val res = firestoreRepo.fetchLeaderboard(category, limit)
            res.onSuccess { list ->
                _leaderboardState.update { it.copy(isLoading = false, entries = list, error = null) }
            }.onFailure { err ->
                _leaderboardState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load leaderboard") }
            }
        }
    }

    fun loadMoreLeaderboard() {
        val cur = _leaderboardState.value
        loadLeaderboard(cur.category, cur.limit + 20L)
    }

    // ==================== ACHIEVEMENTS ====================

    private suspend fun evaluateAndUnlockAchievements(
        lastGame: ActiveGameState,
        didWin: Boolean,
        didCheckmate: Boolean
    ) {
        if (didWin) {
            unlockRealAchievement(AchievementCatalog.FIRST_VICTORY)
        }
        if (didCheckmate) {
            unlockRealAchievement(AchievementCatalog.FIRST_CHECKMATE)
        }
        if (didWin && lastGame.mode == GameMode.COMPUTER && lastGame.difficulty == DifficultyLevel.EXPERT) {
            unlockRealAchievement(AchievementCatalog.BEAT_EXPERT_COMPUTER)
        }

        val allGames = completedGames.value
        val totalWins = allGames.count { it.result == "WIN" } + if (didWin && allGames.none { it.id == lastGame.gameId }) 1 else 0
        if (totalWins >= 5) unlockRealAchievement(AchievementCatalog.FIVE_WINS)
        if (totalWins >= 10) unlockRealAchievement(AchievementCatalog.TEN_WINS)

        // Check genuine winning streak
        var streak = if (didWin) 1 else 0
        if (didWin) {
            for (g in allGames) {
                if (g.id == lastGame.gameId) continue
                if (g.result == "WIN") streak++ else break
            }
        }
        if (streak >= 3) unlockRealAchievement(AchievementCatalog.WINNING_STREAK)
    }

    private suspend fun unlockRealAchievement(achievementId: String) {
        localRepo.unlockAchievement(achievementId)
        if (currentAuthUid != null) {
            firestoreRepo.syncAchievement(achievementId)
        }
    }

    private fun ratingForCategory(profile: UserProfileDto?, category: RatingCategory): Long = when (category) {
        RatingCategory.BULLET -> profile?.bulletRating ?: 1200L
        RatingCategory.BLITZ -> profile?.blitzRating ?: 1200L
        else -> profile?.rapidRating ?: 1200L
    }

    override fun onCleared() {
        super.onCleared()
        puzzleReplyJob?.cancel()
        cancelEngineAndTimers()
        stopCloudListeners()
        soundManager.release()
    }

    private companion object {
        const val TAG = "ChessAppVM"
    }
}
