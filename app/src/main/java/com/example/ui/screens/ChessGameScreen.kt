package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.GameMode
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.core.AppStrings
import com.example.data.local.AppSettings
import com.example.ui.components.CapturedPiecesStrip
import com.example.ui.components.ChessBoardView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ActiveGameState
import java.util.Locale

@Composable
fun ChessGameScreen(
    game: ActiveGameState,
    settings: AppSettings,
    currentUid: String?,
    onMove: (Square, Square, PieceType?) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onOfferDraw: () -> Unit,
    onDeclineDraw: () -> Unit,
    onResign: () -> Unit,
    onRematch: () -> Unit,
    onReplayStep: (Int?) -> Unit,
    onExit: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onExit() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showResignConfirm by remember { mutableStateOf(false) }
    var dismissGameOverBanner by remember(game.gameId, game.status) { mutableStateOf(false) }

    // Determine position currently shown (live vs replay step)
    val displayedPosition = remember(game.position, game.replayIndex, game.moves, game.startFen) {
        val idx = game.replayIndex
        if (idx == null || idx >= game.moves.size) {
            game.position
        } else if (idx <= 0) {
            ChessEngine.parseFen(game.startFen) ?: ChessEngine.initialPosition()
        } else {
            ChessEngine.parseFen(game.moves[idx - 1].fenAfter) ?: game.position
        }
    }

    val displayedLastMove = remember(game.moves, game.replayIndex) {
        val idx = game.replayIndex ?: game.moves.size
        if (idx in 1..game.moves.size) game.moves[idx - 1].move else null
    }

    val (capturedByWhite, capturedByBlack) = remember(displayedPosition) {
        ChessEngine.calculateCapturedPieces(displayedPosition)
    }
    val whiteMaterialAdv = remember(displayedPosition) {
        ChessEngine.materialBalanceForWhite(displayedPosition)
    }

    val topIsWhite = game.boardFlipped
    val topName = if (topIsWhite) game.whiteName else game.blackName
    val bottomName = if (topIsWhite) game.blackName else game.whiteName
    val topTimeMs = if (topIsWhite) game.whiteTimeMs else game.blackTimeMs
    val bottomTimeMs = if (topIsWhite) game.blackTimeMs else game.whiteTimeMs
    val topTurnActive = !game.status.isGameOver && (displayedPosition.turn == if (topIsWhite) PieceColor.WHITE else PieceColor.BLACK)
    val bottomTurnActive = !game.status.isGameOver && (displayedPosition.turn == if (topIsWhite) PieceColor.BLACK else PieceColor.WHITE)

    val moveListState = rememberLazyListState()
    LaunchedEffect(game.moves.size) {
        if (game.moves.isNotEmpty()) {
            moveListState.animateScrollToItem(game.moves.lastIndex)
        }
    }

    fun sharePgn() {
        val pgn = ChessEngine.buildPgn(game.moves, game.whiteName, game.blackName, game.status, startFen = game.startFen)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ChessArena365 Game PGN")
            putExtra(Intent.EXTRA_TEXT, pgn)
        }
        context.startActivity(Intent.createChooser(intent, "Share Chess PGN"))
    }

    fun shareRoomInvite() {
        val code = game.onlineRoomCode ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join my ChessArena365 match!")
            putExtra(
                Intent.EXTRA_TEXT,
                "Challenge me on ChessArena365! Open Play -> Online -> Join Room and enter code: $code (${game.timeControl.label})"
            )
        }
        context.startActivity(Intent.createChooser(intent, "Share Room Invitation"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerLowest,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // 1. Sleek Top Navigation & Match Metadata Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    ) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("game_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                game.isReplayOnly -> "Game Replay"
                                game.mode == GameMode.COMPUTER -> "vs Computer • ${game.difficulty.displayName}"
                                game.mode == GameMode.ONLINE -> if (game.onlineRated) "Online Rated" else "Online Room"
                                else -> "Offline 2 Player"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (displayedPosition.turn == PieceColor.WHITE) Color(0xFFFAF9F2)
                                        else Color(0xFF334155)
                                    )
                                    .border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                            )
                            Text(
                                text = "${game.timeControl.label} • ${if (displayedPosition.turn == PieceColor.WHITE) AppStrings.get("white_turn", settings.language) else AppStrings.get("black_turn", settings.language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    ) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(displayedPosition.toFen()))
                                onShowMessage("FEN copied to clipboard")
                            },
                            modifier = Modifier.testTag("copy_fen_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy FEN", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    ) {
                        IconButton(
                            onClick = { sharePgn() },
                            modifier = Modifier.testTag("share_pgn_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share PGN", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Online Waiting Room Banner
            if (game.mode == GameMode.ONLINE && game.onlineStatus == "WAITING" && !game.onlineRoomCode.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Waiting for Opponent…", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Room Code: ${game.onlineRoomCode}",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(onClick = { shareRoomInvite() }, modifier = Modifier.testTag("share_room_invite_button")) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Invite")
                        }
                    }
                }
            }

            // Incoming Online Draw Offer Banner
            if (game.mode == GameMode.ONLINE && game.drawOfferByUid.isNotEmpty() && game.drawOfferByUid != currentUid && !game.status.isGameOver) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Opponent offered a draw", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onDeclineDraw) { Text("Decline") }
                            Button(onClick = onOfferDraw) { Text("Accept") }
                        }
                    }
                }
            }

            // 2. Top Player Strip
            PlayerClockStrip(
                name = topName,
                playerColor = if (topIsWhite) PieceColor.WHITE else PieceColor.BLACK,
                timeMs = topTimeMs,
                isTimed = game.timeControl.isTimed,
                isActiveTurn = topTurnActive,
                isThinking = game.isComputerThinking && topTurnActive,
                capturedTypes = if (topIsWhite) capturedByWhite else capturedByBlack,
                capturedColor = if (topIsWhite) PieceColor.BLACK else PieceColor.WHITE,
                materialAdv = if (topIsWhite) whiteMaterialAdv else -whiteMaterialAdv,
                pieceStyle = settings.pieceStyle
            )

            if (game.isComputerThinking) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // 3. Interactive 8x8 Luxury Framed Chessboard
            val boardInteractive = !game.isReplayOnly &&
                game.replayIndex == null &&
                !game.status.isGameOver &&
                !game.isComputerThinking &&
                (game.mode != GameMode.COMPUTER || game.position.turn == game.playerColor) &&
                (game.mode != GameMode.ONLINE || (game.onlineStatus == "ACTIVE" && game.position.turn == game.playerColor))

            ChessBoardView(
                position = displayedPosition,
                boardTheme = settings.boardTheme,
                pieceStyle = settings.pieceStyle,
                flipped = game.boardFlipped,
                showLegalMoves = settings.showLegalMoves,
                showCoordinates = settings.showCoordinates,
                interactive = boardInteractive,
                lastMove = displayedLastMove,
                hintMove = game.hintMove,
                animationsEnabled = settings.animationsEnabled,
                onMoveAttempt = onMove
            )

            // 4. Bottom Player Strip
            PlayerClockStrip(
                name = bottomName,
                playerColor = if (topIsWhite) PieceColor.BLACK else PieceColor.WHITE,
                timeMs = bottomTimeMs,
                isTimed = game.timeControl.isTimed,
                isActiveTurn = bottomTurnActive,
                isThinking = game.isComputerThinking && bottomTurnActive,
                capturedTypes = if (topIsWhite) capturedByBlack else capturedByWhite,
                capturedColor = if (topIsWhite) PieceColor.WHITE else PieceColor.BLACK,
                materialAdv = if (topIsWhite) -whiteMaterialAdv else whiteMaterialAdv,
                pieceStyle = settings.pieceStyle
            )

            // 5. Sleek Move History Ribbon & Replay Scrubber
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val activeStep = game.replayIndex ?: game.moves.size
                        Text(
                            text = if (game.replayIndex != null) "Replay $activeStep / ${game.moves.size}" else "Move Log (${game.moves.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(
                                onClick = { onReplayStep(0) },
                                enabled = game.moves.isNotEmpty() && activeStep > 0,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.FirstPage, contentDescription = "First move", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onReplayStep((activeStep - 1).coerceAtLeast(0)) },
                                enabled = game.moves.isNotEmpty() && activeStep > 0,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onReplayStep((activeStep + 1).coerceAtMost(game.moves.size)) },
                                enabled = game.moves.isNotEmpty() && activeStep < game.moves.size,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onReplayStep(if (game.isReplayOnly) game.moves.size else null) },
                                enabled = game.moves.isNotEmpty() && activeStep < game.moves.size,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "Latest move", modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    if (game.moves.isEmpty()) {
                        Text(
                            text = "Tap or drag a 3D piece to make the opening move.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        LazyRow(
                            state = moveListState,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            itemsIndexed(game.moves) { idx, rec ->
                                val isCurrentStep = (game.replayIndex ?: game.moves.size) == idx + 1
                                val prefix = if (rec.moverColor == PieceColor.WHITE) "${rec.moveNumber}." else ""
                                Surface(
                                    color = if (isCurrentStep) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { onReplayStep(idx + 1) }
                                ) {
                                    Text(
                                        text = "$prefix${rec.san}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isCurrentStep) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrentStep) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Tactile Glassy Action Dock
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GameActionChip(
                        icon = Icons.Default.SwapVert,
                        label = AppStrings.get("flip", settings.language),
                        onClick = onFlip,
                        tag = "action_flip_board"
                    )
                    if (game.mode != GameMode.ONLINE && !game.isReplayOnly) {
                        GameActionChip(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            label = AppStrings.get("undo", settings.language),
                            enabled = game.moves.isNotEmpty() && !game.status.isGameOver,
                            onClick = onUndo,
                            tag = "action_undo"
                        )
                    }
                    if (game.mode == GameMode.COMPUTER && !game.isReplayOnly) {
                        GameActionChip(
                            icon = Icons.Default.Lightbulb,
                            label = AppStrings.get("hint", settings.language),
                            tint = MaterialTheme.colorScheme.secondary,
                            enabled = !game.status.isGameOver && !game.isComputerThinking,
                            onClick = onHint,
                            tag = "action_hint"
                        )
                    }
                    if (!game.isReplayOnly && !game.status.isGameOver) {
                        val isWaitingOnlineRoom = game.mode == GameMode.ONLINE && game.onlineStatus == "WAITING"
                        if (!isWaitingOnlineRoom) {
                            GameActionChip(
                                icon = Icons.Default.Handshake,
                                label = AppStrings.get("offer_draw", settings.language),
                                onClick = onOfferDraw,
                                tag = "action_draw"
                            )
                        }
                        GameActionChip(
                            icon = Icons.Default.Flag,
                            label = if (isWaitingOnlineRoom) "Cancel" else AppStrings.get("resign", settings.language),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showResignConfirm = true },
                            tag = "action_resign"
                        )
                    } else {
                        GameActionChip(
                            icon = Icons.Default.Refresh,
                            label = AppStrings.get("rematch", settings.language),
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onRematch,
                            tag = "action_rematch"
                        )
                    }
                }
            }

            if (game.onlineError != null) {
                Text(
                    text = game.onlineError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Resign Confirmation Dialog
    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            title = { Text("Resign Match?") },
            text = { Text("Are you sure you want to resign this game?") },
            confirmButton = {
                Button(
                    onClick = {
                        showResignConfirm = false
                        onResign()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Resign")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Celebratory Royal Game Over Dialog
    if (game.status.isGameOver && !game.isReplayOnly && !dismissGameOverBanner) {
        AlertDialog(
            onDismissRequest = { dismissGameOverBanner = true },
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = game.status.displayTitle(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${game.whiteName} vs ${game.blackName}", style = MaterialTheme.typography.titleSmall)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Result ${game.status.pgnResultToken()} • ${game.moves.size} plies",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("dialog_rematch_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rematch")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { sharePgn() }) { Text("Share PGN") }
                    TextButton(onClick = { dismissGameOverBanner = true }) { Text("Inspect") }
                }
            }
        )
    }
}

@Composable
private fun PlayerClockStrip(
    name: String,
    playerColor: PieceColor,
    timeMs: Long,
    isTimed: Boolean,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    capturedTypes: List<PieceType>,
    capturedColor: PieceColor,
    materialAdv: Int,
    pieceStyle: com.example.ui.theme.PieceStyle
) {
    val activeBorderBrush = Brush.horizontalGradient(
        colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isActiveTurn) {
                    Modifier.border(1.6.dp, activeBorderBrush, RoundedCornerShape(16.dp))
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isActiveTurn) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                Color.Transparent
                            )
                        )
                    } else {
                        Brush.horizontalGradient(colors = listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // 3D King Side Emblem (instant visual cue for White vs Black)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (playerColor == PieceColor.WHITE) Color(0xFF283548) else Color(0xFF141C2B)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isActiveTurn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            id = if (playerColor == PieceColor.WHITE) R.drawable.piece_3d_wk else R.drawable.piece_3d_bk
                        ),
                        contentDescription = if (playerColor == PieceColor.WHITE) "White player" else "Black player",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isActiveTurn) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isThinking) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Thinking…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    CapturedPiecesStrip(
                        capturedTypes = capturedTypes,
                        capturedPieceColor = capturedColor,
                        materialAdvantage = materialAdv,
                        pieceStyle = pieceStyle
                    )
                }
            }

            if (isTimed) {
                Spacer(modifier = Modifier.width(8.dp))
                val lowTime = timeMs < 30_000L
                Surface(
                    color = when {
                        isActiveTurn && lowTime -> MaterialTheme.colorScheme.error
                        isActiveTurn -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = when {
                            isActiveTurn && lowTime -> Color(0xFFFCA5A5)
                            isActiveTurn -> Color(0xFFD9F99D)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(11.dp)
                    )
                ) {
                    Text(
                        text = formatClockMillis(timeMs),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isActiveTurn && lowTime -> Color.White
                            isActiveTurn -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GameActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    tag: String
) {
    val activeTint = tint ?: MaterialTheme.colorScheme.onSurface
    val finalTint = if (enabled) activeTint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(width = 66.dp, height = 52.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (enabled && tint != null) tint.copy(alpha = 0.10f) else Color.Transparent
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = finalTint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = finalTint
        )
    }
}

fun formatClockMillis(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (clamped < 20_000L) {
        val tenths = (clamped % 1000L) / 100L
        String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
