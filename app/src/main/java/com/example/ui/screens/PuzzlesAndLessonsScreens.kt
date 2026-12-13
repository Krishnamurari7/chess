package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.content.ChessLesson
import com.example.chess.content.ChessPuzzle
import com.example.chess.content.LessonRepository
import com.example.chess.content.PuzzleCategory
import com.example.chess.content.PuzzleRepository
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.local.AppSettings
import com.example.data.local.LocalLessonProgressEntity
import com.example.data.local.LocalPuzzleProgressEntity
import com.example.ui.components.ChessBoardView
import com.example.ui.viewmodel.LessonSessionState
import com.example.ui.viewmodel.PuzzleSessionState

@Composable
fun PuzzlesScreen(
    settings: AppSettings,
    puzzleSession: PuzzleSessionState,
    progressList: List<LocalPuzzleProgressEntity>,
    autoOpenTrigger: Int = 0,
    onSelectPuzzle: (ChessPuzzle) -> Unit,
    onPuzzleMove: (Square, Square, PieceType?) -> Unit,
    onHint: () -> Unit,
    onRetry: () -> Unit,
    onNextPuzzle: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<PuzzleCategory?>(null) }
    var solverOpen by remember { mutableStateOf(false) }

    LaunchedEffect(autoOpenTrigger) {
        if (autoOpenTrigger > 0) {
            solverOpen = true
        }
    }

    val solvedIds = remember(progressList) {
        progressList.filter { it.solved }.map { it.puzzleId }.toSet()
    }
    val filteredPuzzles = remember(selectedCategory) {
        if (selectedCategory == null) PuzzleRepository.allPuzzles
        else PuzzleRepository.allPuzzles.filter { it.category == selectedCategory }
    }
    val dailyPuzzle = remember { PuzzleRepository.getDailyPuzzle() }

    if (solverOpen) {
        BackHandler { solverOpen = false }
        PuzzleSolverView(
            settings = settings,
            session = puzzleSession,
            onMove = onPuzzleMove,
            onHint = onHint,
            onRetry = onRetry,
            onNext = onNextPuzzle,
            onBack = { solverOpen = false }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = AppStrings.get("puzzles_title", settings.language),
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                val fraction = solvedIds.size.toFloat() / PuzzleRepository.allPuzzles.size.coerceAtLeast(1)
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${solvedIds.size} of ${PuzzleRepository.allPuzzles.size} tactical puzzles solved • 100% offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Daily Puzzle Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectPuzzle(dailyPuzzle)
                            solverOpen = true
                        }
                        .testTag("puzzles_daily_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("DAILY PUZZLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(dailyPuzzle.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${dailyPuzzle.category.displayName} • Rating ${dailyPuzzle.difficultyRating}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = {
                                onSelectPuzzle(dailyPuzzle)
                                solverOpen = true
                            }
                        ) {
                            Text("Solve")
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${PuzzleRepository.allPuzzles.size})") }
                        )
                    }
                    items(PuzzleCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(if (settings.language == AppLanguage.HINDI) cat.hindiName else cat.displayName)
                            }
                        )
                    }
                }
            }

            items(filteredPuzzles, key = { it.id }) { puzzle ->
                val isSolved = puzzle.id in solvedIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectPuzzle(puzzle)
                            solverOpen = true
                        }
                        .testTag("puzzle_item_${puzzle.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.Extension,
                                contentDescription = null,
                                tint = if (isSolved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(puzzle.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${puzzle.category.displayName} • Rating ${puzzle.difficultyRating}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = if (isSolved) "Solved" else "Play",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSolved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PuzzleSolverView(
    settings: AppSettings,
    session: PuzzleSessionState,
    onMove: (Square, Square, PieceType?) -> Unit,
    onHint: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("puzzle_solver_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to puzzle list")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.puzzle.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${session.puzzle.category.displayName} • Rating ${session.puzzle.difficultyRating} • ${if (session.position.turn == PieceColor.WHITE) "White" else "Black"} to play",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val puzzleFlipped = remember(session.puzzle.id) {
                com.example.chess.engine.ChessEngine.parseFen(session.puzzle.fen)?.turn == PieceColor.BLACK
            }

            ChessBoardView(
                position = session.position,
                boardTheme = settings.boardTheme,
                pieceStyle = settings.pieceStyle,
                flipped = puzzleFlipped,
                showLegalMoves = settings.showLegalMoves,
                showCoordinates = settings.showCoordinates,
                interactive = !session.isSolved && !session.isWaitingForReply,
                lastMove = session.lastMove,
                hintSquare = session.hintSquare,
                animationsEnabled = settings.animationsEnabled,
                onMoveAttempt = onMove
            )

            if (session.feedbackMessage != null) {
                val bg = when {
                    session.isSolved -> MaterialTheme.colorScheme.primaryContainer
                    session.isWrongAttempt -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val fg = when {
                    session.isSolved -> MaterialTheme.colorScheme.onPrimaryContainer
                    session.isWrongAttempt -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                }
                Surface(color = bg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = session.feedbackMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onHint,
                    enabled = !session.isSolved,
                    modifier = Modifier.weight(1f).testTag("puzzle_hint_button")
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hint")
                }
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).testTag("puzzle_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Retry")
                }
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("puzzle_next_button")
                ) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun LessonsScreen(
    settings: AppSettings,
    lessonSession: LessonSessionState,
    completedLessons: List<LocalLessonProgressEntity>,
    onLanguageChange: (AppLanguage) -> Unit,
    onSelectLesson: (ChessLesson) -> Unit,
    onLessonMove: (Square, Square, PieceType?) -> Unit,
    onResetLesson: () -> Unit,
    onExit: () -> Unit
) {
    var detailOpen by remember { mutableStateOf(false) }
    val completedIds = remember(completedLessons) {
        completedLessons.filter { it.completed }.map { it.lessonId }.toSet()
    }
    val isHindi = settings.language == AppLanguage.HINDI

    BackHandler {
        if (detailOpen) detailOpen = false else onExit()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (detailOpen) {
            val lesson = lessonSession.lesson
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { detailOpen = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = if (isHindi) lesson.titleHi else lesson.titleEn,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    FilterChip(
                        selected = isHindi,
                        onClick = { onLanguageChange(if (isHindi) AppLanguage.ENGLISH else AppLanguage.HINDI) },
                        label = { Text(if (isHindi) "EN" else "हिन्दी") }
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isHindi) lesson.explanationHi else lesson.explanationEn,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Practice: ${if (isHindi) lesson.practicePromptHi else lesson.practicePromptEn}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                ChessBoardView(
                    position = lessonSession.position,
                    boardTheme = settings.boardTheme,
                    pieceStyle = settings.pieceStyle,
                    flipped = false,
                    showLegalMoves = true,
                    showCoordinates = true,
                    interactive = !lessonSession.completedNow,
                    lastMove = lessonSession.lastMove,
                    animationsEnabled = settings.animationsEnabled,
                    onMoveAttempt = onLessonMove
                )

                if (lessonSession.feedbackMessage != null) {
                    Surface(
                        color = if (lessonSession.completedNow) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lessonSession.feedbackMessage,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onResetLesson, modifier = Modifier.weight(1f)) {
                        Text("Reset Board")
                    }
                    val nextLesson = LessonRepository.allLessons.firstOrNull { it.number == lesson.number + 1 }
                    if (nextLesson != null) {
                        Button(
                            onClick = { onSelectLesson(nextLesson) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next Lesson")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onExit, modifier = Modifier.testTag("lessons_back_button")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Text(
                                text = AppStrings.get("lessons_title", settings.language),
                                style = MaterialTheme.typography.headlineLarge
                            )
                        }
                        FilterChip(
                            selected = isHindi,
                            onClick = { onLanguageChange(if (isHindi) AppLanguage.ENGLISH else AppLanguage.HINDI) },
                            label = { Text(if (isHindi) "English" else "हिन्दी") },
                            modifier = Modifier.testTag("lessons_lang_toggle")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { completedIds.size.toFloat() / LessonRepository.allLessons.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${completedIds.size}/${LessonRepository.allLessons.size} interactive lessons completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(LessonRepository.allLessons, key = { it.id }) { lesson ->
                    val done = lesson.id in completedIds
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectLesson(lesson)
                                detailOpen = true
                            }
                            .testTag("lesson_card_${lesson.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (done) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.primary)
                                } else {
                                    Text("${lesson.number}", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) lesson.titleHi else lesson.titleEn,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isHindi) lesson.summaryHi else lesson.summaryEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }
    }
}
