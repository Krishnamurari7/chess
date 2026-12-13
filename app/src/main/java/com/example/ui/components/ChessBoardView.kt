package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessPiece
import com.example.chess.engine.ChessPosition
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.ui.theme.BoardTheme
import com.example.ui.theme.PieceStyle
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val SmoothSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@DrawableRes
fun piece3dDrawableRes(piece: ChessPiece): Int = when (piece.color) {
    PieceColor.WHITE -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_3d_wk
        PieceType.QUEEN -> R.drawable.piece_3d_wq
        PieceType.ROOK -> R.drawable.piece_3d_wr
        PieceType.BISHOP -> R.drawable.piece_3d_wb
        PieceType.KNIGHT -> R.drawable.piece_3d_wn
        PieceType.PAWN -> R.drawable.piece_3d_wp
    }
    PieceColor.BLACK -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_3d_bk
        PieceType.QUEEN -> R.drawable.piece_3d_bq
        PieceType.ROOK -> R.drawable.piece_3d_br
        PieceType.BISHOP -> R.drawable.piece_3d_bb
        PieceType.KNIGHT -> R.drawable.piece_3d_bn
        PieceType.PAWN -> R.drawable.piece_3d_bp
    }
}

@Composable
private fun rememberPiece3dBitmaps(): Map<ChessPiece, ImageBitmap> {
    val wk = ImageBitmap.imageResource(R.drawable.piece_3d_wk)
    val wq = ImageBitmap.imageResource(R.drawable.piece_3d_wq)
    val wr = ImageBitmap.imageResource(R.drawable.piece_3d_wr)
    val wb = ImageBitmap.imageResource(R.drawable.piece_3d_wb)
    val wn = ImageBitmap.imageResource(R.drawable.piece_3d_wn)
    val wp = ImageBitmap.imageResource(R.drawable.piece_3d_wp)
    val bk = ImageBitmap.imageResource(R.drawable.piece_3d_bk)
    val bq = ImageBitmap.imageResource(R.drawable.piece_3d_bq)
    val br = ImageBitmap.imageResource(R.drawable.piece_3d_br)
    val bb = ImageBitmap.imageResource(R.drawable.piece_3d_bb)
    val bn = ImageBitmap.imageResource(R.drawable.piece_3d_bn)
    val bp = ImageBitmap.imageResource(R.drawable.piece_3d_bp)
    return remember(wk, wq, wr, wb, wn, wp, bk, bq, br, bb, bn, bp) {
        mapOf(
            ChessPiece(PieceColor.WHITE, PieceType.KING) to wk,
            ChessPiece(PieceColor.WHITE, PieceType.QUEEN) to wq,
            ChessPiece(PieceColor.WHITE, PieceType.ROOK) to wr,
            ChessPiece(PieceColor.WHITE, PieceType.BISHOP) to wb,
            ChessPiece(PieceColor.WHITE, PieceType.KNIGHT) to wn,
            ChessPiece(PieceColor.WHITE, PieceType.PAWN) to wp,
            ChessPiece(PieceColor.BLACK, PieceType.KING) to bk,
            ChessPiece(PieceColor.BLACK, PieceType.QUEEN) to bq,
            ChessPiece(PieceColor.BLACK, PieceType.ROOK) to br,
            ChessPiece(PieceColor.BLACK, PieceType.BISHOP) to bb,
            ChessPiece(PieceColor.BLACK, PieceType.KNIGHT) to bn,
            ChessPiece(PieceColor.BLACK, PieceType.PAWN) to bp
        )
    }
}

private data class SnapBackState(
    val square: Square,
    val piece: ChessPiece,
    val startCenter: Offset
)

@Composable
fun ChessBoardView(
    position: ChessPosition,
    boardTheme: BoardTheme,
    pieceStyle: PieceStyle,
    flipped: Boolean,
    showLegalMoves: Boolean,
    showCoordinates: Boolean,
    interactive: Boolean,
    lastMove: ChessMove? = null,
    hintMove: ChessMove? = null,
    hintSquare: Square? = null,
    animationsEnabled: Boolean = true,
    onMoveAttempt: (from: Square, to: Square, promotion: PieceType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val pieceBitmaps = rememberPiece3dBitmaps()
    val scope = rememberCoroutineScope()

    var selectedSquare by remember(position) { mutableStateOf<Square?>(null) }
    var draggingFrom by remember(position) { mutableStateOf<Square?>(null) }
    var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredDragSquare by remember(position) { mutableStateOf<Square?>(null) }
    var pendingPromotion by remember(position) { mutableStateOf<Pair<Square, Square>?>(null) }

    // Smooth move slide + arc lift animation state
    var previousPosition by remember { mutableStateOf(position) }
    var animatingMove by remember { mutableStateOf<ChessMove?>(null) }
    var lastDragDropMove by remember { mutableStateOf<Pair<Square, Square>?>(null) }
    val moveProgress = remember { Animatable(1f) }

    // Smooth snap-back animation when an invalid drag is released
    var snapBackState by remember(position) { mutableStateOf<SnapBackState?>(null) }
    val snapBackProgress = remember { Animatable(1f) }

    // Spring-animated selection lift & drag pickup scale
    val selectedLift by animateFloatAsState(
        targetValue = if (selectedSquare != null && draggingFrom == null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "selected_piece_lift"
    )
    val dragLift by animateFloatAsState(
        targetValue = if (draggingFrom != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f),
        label = "drag_piece_lift"
    )

    LaunchedEffect(position, lastMove, animationsEnabled) {
        val posChanged = previousPosition != position
        val justDropped = lastDragDropMove != null && lastMove != null &&
            lastDragDropMove == (lastMove.from to lastMove.to)
        lastDragDropMove = null
        previousPosition = position

        if (animationsEnabled && posChanged && lastMove != null && !justDropped &&
            position.pieceAt(lastMove.to) != null
        ) {
            animatingMove = lastMove
            moveProgress.snapTo(0f)
            moveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 235, easing = SmoothSlideEasing)
            )
            animatingMove = null
        } else {
            animatingMove = null
            moveProgress.snapTo(1f)
        }
    }

    val legalTargets = remember(position, selectedSquare, draggingFrom, interactive) {
        val activeFrom = draggingFrom ?: selectedSquare
        if (interactive && activeFrom != null) {
            ChessEngine.legalMovesFrom(position, activeFrom).map { it.to }.toSet()
        } else emptySet()
    }

    val checkedKingSquare = remember(position) {
        if (ChessEngine.isInCheck(position, position.turn)) {
            ChessEngine.findKing(position, position.turn)
        } else null
    }

    val latestOnMoveAttempt by rememberUpdatedState(onMoveAttempt)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)

    fun offsetToSquare(offset: Offset, boardPx: Float): Square? {
        if (boardPx <= 0f) return null
        if (offset.x < 0f || offset.x >= boardPx || offset.y < 0f || offset.y >= boardPx) return null
        val sqSize = boardPx / 8f
        val col = (offset.x / sqSize).toInt().coerceIn(0, 7)
        val row = (offset.y / sqSize).toInt().coerceIn(0, 7)
        val rank = if (flipped) row else 7 - row
        val file = if (flipped) 7 - col else col
        return Square(rank, file)
    }

    fun squareToTopLeft(sq: Square, sqSize: Float): Offset {
        val row = if (flipped) sq.rank else 7 - sq.rank
        val col = if (flipped) 7 - sq.file else sq.file
        return Offset(col * sqSize, row * sqSize)
    }

    fun squareCenter(sq: Square, sqSize: Float): Offset {
        val tl = squareToTopLeft(sq, sqSize)
        return Offset(tl.x + sqSize / 2f, tl.y + sqSize / 2f)
    }

    fun dispatchMove(from: Square, to: Square, fromDrag: Boolean = false) {
        if (ChessEngine.isPromotionRequired(position, from, to)) {
            pendingPromotion = from to to
        } else {
            if (fromDrag) {
                lastDragDropMove = from to to
            }
            latestOnMoveAttempt(from, to, null)
        }
        selectedSquare = null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF283244), Color(0xFF141B29), Color(0xFF1E2738))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x88F59E0B),
                        Color(0x33F8FAFC),
                        Color(0x66D97706)
                    )
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(5.dp)
            .clip(RoundedCornerShape(13.dp))
            .border(1.dp, Color(0xAA090D16), RoundedCornerShape(13.dp))
            .testTag("chess_board")
    ) {
        val boardSizeDp = minOf(maxWidth, maxHeight)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(position, flipped, interactive) {
                    if (!interactive) return@pointerInput
                    val dragThresholdPx = viewConfiguration.touchSlop * 0.45f

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val boardPx = size.width.toFloat()
                        val sqSize = boardPx / 8f
                        val downSq = offsetToSquare(down.position, boardPx) ?: return@awaitEachGesture

                        val prevSelected = selectedSquare
                        val isTapMoveTarget = prevSelected != null &&
                            ChessEngine.legalMovesFrom(position, prevSelected).any { it.to == downSq }
                        val downPiece = position.pieceAt(downSq)
                        val isOwnPiece = downPiece != null && downPiece.color == position.turn

                        if (isTapMoveTarget) {
                            // Fast tap-to-move: execute smoothly on release if finger stays on target
                            var movedAway = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if ((change.position - down.position).getDistance() > sqSize * 0.65f) {
                                    movedAway = true
                                }
                                if (change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    if (!movedAway) {
                                        dispatchMove(prevSelected, downSq, fromDrag = false)
                                    }
                                    break
                                }
                            }
                            return@awaitEachGesture
                        }

                        if (!isOwnPiece) {
                            selectedSquare = null
                            return@awaitEachGesture
                        }

                        // Touching an own piece: select immediately for snappy visual lift + legal indicators
                        val wasAlreadySelected = (prevSelected == downSq)
                        selectedSquare = downSq
                        snapBackState = null

                        var isDragging = false
                        var lastPos = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            lastPos = change.position

                            if (change.changedToUpIgnoreConsumed()) {
                                change.consume()
                                if (isDragging) {
                                    val targetSq = offsetToSquare(lastPos, boardPx)
                                    val isLegalDrop = targetSq != null && targetSq != downSq &&
                                        ChessEngine.legalMovesFrom(position, downSq).any { it.to == targetSq }

                                    draggingFrom = null
                                    hoveredDragSquare = null

                                    if (isLegalDrop && targetSq != null) {
                                        dispatchMove(downSq, targetSq, fromDrag = true)
                                    } else {
                                        // Smoothly snap piece back to origin square
                                        if (latestAnimationsEnabled && targetSq != downSq) {
                                            val liftedStart = Offset(lastPos.x, lastPos.y - sqSize * 0.42f)
                                            snapBackState = SnapBackState(downSq, downPiece, liftedStart)
                                            scope.launch {
                                                snapBackProgress.snapTo(0f)
                                                snapBackProgress.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(175, easing = FastOutSlowInEasing)
                                                )
                                                snapBackState = null
                                            }
                                        }
                                        selectedSquare = if (targetSq == downSq) downSq else null
                                    }
                                } else {
                                    // Clean tap on own piece: toggle selection
                                    selectedSquare = if (wasAlreadySelected) null else downSq
                                }
                                break
                            }

                            val dist = (lastPos - down.position).getDistance()
                            if (!isDragging && dist >= dragThresholdPx) {
                                isDragging = true
                                draggingFrom = downSq
                            }

                            if (isDragging) {
                                change.consume()
                                dragPointerOffset = lastPos
                                hoveredDragSquare = offsetToSquare(lastPos, boardPx)
                            }
                        }
                    }
                }
        ) {
            val sqSize = size.width / 8f
            val activeAnim = animatingMove
            val animT = moveProgress.value
            val isAnimRunning = activeAnim != null && animT < 1f

            // Identify squares currently in motion so static pass skips them cleanly
            val animatedToSquare = if (isAnimRunning) activeAnim?.to else null
            val castleRookAnim: Pair<Square, Square>? = if (isAnimRunning && activeAnim != null) {
                val r = activeAnim.from.rank
                when {
                    activeAnim.isCastleKingside -> Square(r, 7) to Square(r, 5)
                    activeAnim.isCastleQueenside -> Square(r, 0) to Square(r, 3)
                    else -> null
                }
            } else null
            val snapSq = snapBackState?.square

            // 1. Draw 64 squares & highlights
            for (row in 0..7) {
                for (col in 0..7) {
                    val rank = if (flipped) row else 7 - row
                    val file = if (flipped) 7 - col else col
                    val sq = Square(rank, file)
                    val isLight = (rank + file) % 2 == 1
                    val topLeft = Offset(col * sqSize, row * sqSize)

                    val baseColor = when {
                        lastMove != null && (sq == lastMove.from || sq == lastMove.to) ->
                            if (isLight) boardTheme.lastMoveLight else boardTheme.lastMoveDark
                        else -> if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                    }
                    drawRect(color = baseColor, topLeft = topLeft, size = Size(sqSize, sqSize))

                    if (sq == selectedSquare) {
                        drawRect(color = boardTheme.selectedSquare, topLeft = topLeft, size = Size(sqSize, sqSize))
                    }

                    // Live drag target highlight when hovering over a legal destination
                    if (draggingFrom != null && sq == hoveredDragSquare && sq in legalTargets) {
                        drawRect(
                            color = Color(0x5584CC16),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                        drawRect(
                            color = Color(0xEEBEF264),
                            topLeft = Offset(topLeft.x + sqSize * 0.04f, topLeft.y + sqSize * 0.04f),
                            size = Size(sqSize * 0.92f, sqSize * 0.92f),
                            style = Stroke(width = sqSize * 0.065f)
                        )
                    }

                    if (sq == hintSquare || (hintMove != null && (sq == hintMove.from || sq == hintMove.to))) {
                        drawRect(
                            color = Color(0x88F59E0B),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    if (sq == checkedKingSquare) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xEEEF4444), Color(0x88DC2626), Color.Transparent),
                                center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f),
                                radius = sqSize * 0.65f
                            ),
                            radius = sqSize * 0.65f,
                            center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        )
                    }

                    // 2. Draw legal move dots under/around pieces
                    val piece = position.pieceAt(sq)
                    if (showLegalMoves && sq in legalTargets && piece == null) {
                        val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        drawCircle(
                            color = Color(0x660F172A),
                            radius = sqSize * 0.165f,
                            center = center
                        )
                        drawCircle(
                            color = Color(0x44F8FAFC),
                            radius = sqSize * 0.075f,
                            center = center
                        )
                    }
                }
            }

            // 3. Draw static pieces (back-to-front row order so taller 3D tops overlap naturally)
            for (row in 0..7) {
                for (col in 0..7) {
                    val rank = if (flipped) row else 7 - row
                    val file = if (flipped) 7 - col else col
                    val sq = Square(rank, file)
                    val topLeft = Offset(col * sqSize, row * sqSize)
                    val piece = position.pieceAt(sq)

                    val skipStatic = sq == draggingFrom ||
                        sq == animatedToSquare ||
                        sq == castleRookAnim?.second ||
                        sq == snapSq

                    if (piece != null && !skipStatic) {
                        val isSel = sq == selectedSquare && draggingFrom == null
                        val lift = if (isSel) selectedLift * 0.42f else 0f
                        drawChessPiece(
                            piece = piece,
                            style = pieceStyle,
                            pieceBitmaps = pieceBitmaps,
                            topLeft = topLeft,
                            squareSize = sqSize,
                            elevation = lift
                        )
                    }

                    // Capture target ring around enemy piece
                    if (showLegalMoves && sq in legalTargets && piece != null) {
                        val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        drawCircle(
                            color = Color(0xAA0F172A),
                            radius = sqSize * 0.45f,
                            center = center,
                            style = Stroke(width = sqSize * 0.085f)
                        )
                    }
                }
            }

            // 4. Draw fading captured piece + landing impact ripple during move animation
            if (isAnimRunning && activeAnim != null) {
                val captured = activeAnim.capturedPiece
                if (captured != null && animT < 0.65f) {
                    val fadeT = (animT / 0.65f).coerceIn(0f, 1f)
                    val capSq = if (activeAnim.isEnPassant) {
                        Square(activeAnim.from.rank, activeAnim.to.file)
                    } else {
                        activeAnim.to
                    }
                    val capCenter = squareCenter(capSq, sqSize)
                    val capScale = 1f - 0.42f * fadeT
                    val scaledSize = sqSize * capScale
                    drawChessPiece(
                        piece = captured,
                        style = pieceStyle,
                        pieceBitmaps = pieceBitmaps,
                        topLeft = Offset(capCenter.x - scaledSize / 2f, capCenter.y - scaledSize / 2f),
                        squareSize = scaledSize,
                        alpha = (1f - fadeT).coerceIn(0f, 1f),
                        elevation = 0f
                    )
                }

                // Castled Rook smooth slide
                if (castleRookAnim != null) {
                    val (rookFrom, rookTo) = castleRookAnim
                    val rookPiece = position.pieceAt(rookTo)
                    if (rookPiece != null) {
                        val rStart = squareToTopLeft(rookFrom, sqSize)
                        val rEnd = squareToTopLeft(rookTo, sqSize)
                        val rPos = Offset(
                            rStart.x + (rEnd.x - rStart.x) * animT,
                            rStart.y + (rEnd.y - rStart.y) * animT
                        )
                        val arc = sin(animT * PI).toFloat()
                        drawChessPiece(
                            piece = rookPiece,
                            style = pieceStyle,
                            pieceBitmaps = pieceBitmaps,
                            topLeft = rPos,
                            squareSize = sqSize,
                            elevation = arc * 0.35f
                        )
                    }
                }

                // Moving primary piece with smooth parabolic 3D lift arc
                val movingPiece = position.pieceAt(activeAnim.to)
                if (movingPiece != null) {
                    val startTl = squareToTopLeft(activeAnim.from, sqSize)
                    val endTl = squareToTopLeft(activeAnim.to, sqSize)
                    val currentTl = Offset(
                        startTl.x + (endTl.x - startTl.x) * animT,
                        startTl.y + (endTl.y - startTl.y) * animT
                    )
                    val arc = sin(animT * PI).toFloat()
                    val isKnightJump = movingPiece.type == PieceType.KNIGHT
                    val arcElevation = arc * if (isKnightJump) 0.92f else 0.50f

                    drawChessPiece(
                        piece = movingPiece,
                        style = pieceStyle,
                        pieceBitmaps = pieceBitmaps,
                        topLeft = currentTl,
                        squareSize = sqSize,
                        elevation = arcElevation
                    )
                }

                // Subtle landing ripple as the piece settles onto the destination square
                if (animT > 0.62f) {
                    val rippleT = ((animT - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    val destCenter = squareCenter(activeAnim.to, sqSize)
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = (1f - rippleT) * 0.55f),
                        radius = sqSize * (0.18f + rippleT * 0.32f),
                        center = destCenter,
                        style = Stroke(width = sqSize * (0.06f * (1f - rippleT * 0.5f)))
                    )
                }
            }

            // 5. Draw snap-back piece smoothly returning to its origin square after an invalid drop
            val snap = snapBackState
            if (snap != null) {
                val t = snapBackProgress.value
                val targetCenter = squareCenter(snap.square, sqSize)
                val curCenter = Offset(
                    snap.startCenter.x + (targetCenter.x - snap.startCenter.x) * t,
                    snap.startCenter.y + (targetCenter.y - snap.startCenter.y) * t
                )
                val remainingLift = (1f - t) * 0.85f
                drawChessPiece(
                    piece = snap.piece,
                    style = pieceStyle,
                    pieceBitmaps = pieceBitmaps,
                    topLeft = Offset(curCenter.x - sqSize / 2f, curCenter.y - sqSize / 2f),
                    squareSize = sqSize,
                    elevation = remainingLift
                )
            }

            // 6. Draw floating dragged piece lifted cleanly above finger
            val dragSq = draggingFrom
            val draggedPiece = dragSq?.let { position.pieceAt(it) }
            if (draggedPiece != null) {
                val liftElevation = 0.35f + dragLift * 0.85f
                val fingerLiftY = sqSize * 0.42f * dragLift
                drawChessPiece(
                    piece = draggedPiece,
                    style = pieceStyle,
                    pieceBitmaps = pieceBitmaps,
                    topLeft = Offset(
                        dragPointerOffset.x - sqSize / 2f,
                        dragPointerOffset.y - sqSize / 2f - fingerLiftY
                    ),
                    squareSize = sqSize,
                    elevation = liftElevation
                )
            }
        }

        // 7. Crisp board coordinates overlay
        if (showCoordinates) {
            val sqDp = boardSizeDp / 8f
            for (i in 0..7) {
                val rankLabel = if (flipped) "${i + 1}" else "${8 - i}"
                val fileLabel = if (flipped) "${'h' - i}" else "${'a' + i}"
                val isLightLeft = if (flipped) (i + 7) % 2 == 1 else ((7 - i) + 0) % 2 == 1
                val isLightBottom = if (flipped) (7 + (7 - i)) % 2 == 1 else (0 + i) % 2 == 1

                Text(
                    text = rankLabel,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = FontWeight.Bold,
                    color = if (isLightLeft) boardTheme.darkSquare else boardTheme.lightSquare,
                    modifier = Modifier
                        .padding(start = 3.dp, top = sqDp * i + 1.dp)
                        .align(Alignment.TopStart)
                )
                Text(
                    text = fileLabel,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = FontWeight.Bold,
                    color = if (isLightBottom) boardTheme.darkSquare else boardTheme.lightSquare,
                    modifier = Modifier
                        .padding(start = sqDp * (i + 1) - 10.dp, bottom = 1.dp)
                        .align(Alignment.BottomStart)
                )
            }
        }
    }

    // Pawn Promotion Modal
    val promoPair = pendingPromotion
    if (promoPair != null) {
        PromotionPickerDialog(
            color = position.turn,
            pieceStyle = pieceStyle,
            onSelect = { promoType ->
                pendingPromotion = null
                latestOnMoveAttempt(promoPair.first, promoPair.second, promoType)
            },
            onDismiss = { pendingPromotion = null }
        )
    }
}

@Composable
private fun PromotionPickerDialog(
    color: PieceColor,
    pieceStyle: PieceStyle,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote Pawn", style = MaterialTheme.typography.titleLarge) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                options.forEach { type ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(type) }
                            .testTag("promote_${type.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            ChessPieceIcon(
                                piece = ChessPiece(color, type),
                                style = pieceStyle,
                                size = 44.dp
                            )
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun ChessPieceIcon(
    piece: ChessPiece,
    style: PieceStyle = PieceStyle.ROYAL_3D,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    if (style == PieceStyle.ROYAL_3D) {
        Image(
            painter = painterResource(id = piece3dDrawableRes(piece)),
            contentDescription = "${piece.color.name.lowercase()} ${piece.type.displayName}",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    } else {
        Canvas(modifier = modifier.size(size)) {
            drawVectorChessPiece(piece, style, Offset.Zero, this.size.minDimension)
        }
    }
}

@Composable
fun CapturedPiecesStrip(
    capturedTypes: List<PieceType>,
    capturedPieceColor: PieceColor,
    materialAdvantage: Int,
    pieceStyle: PieceStyle,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(24.dp)
    ) {
        capturedTypes.take(12).forEach { type ->
            ChessPieceIcon(
                piece = ChessPiece(capturedPieceColor, type),
                style = pieceStyle,
                size = 19.dp
            )
        }
        if (materialAdvantage > 0) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "+$materialAdvantage",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Renders either the high-resolution 3D sculpted luxury piece with dynamic elevation & drop shadow,
 * or the fallback 2D vector style when selected in Settings.
 */
private fun DrawScope.drawChessPiece(
    piece: ChessPiece,
    style: PieceStyle,
    pieceBitmaps: Map<ChessPiece, ImageBitmap>,
    topLeft: Offset,
    squareSize: Float,
    alpha: Float = 1f,
    elevation: Float = 0f
) {
    val scale = 1f + elevation * 0.16f
    val liftY = elevation * squareSize * 0.19f
    val scaledSize = squareSize * scale
    val centerX = topLeft.x + squareSize / 2f
    val centerY = topLeft.y + squareSize / 2f

    if (style == PieceStyle.ROYAL_3D) {
        val bitmap = pieceBitmaps[piece]
        if (bitmap != null) {
            // Dynamic 3D ground shadow directly beneath the piece base
            val shadowWidth = squareSize * (0.64f + elevation * 0.10f)
            val shadowHeight = squareSize * (0.17f + elevation * 0.04f)
            val shadowAlpha = ((0.44f - elevation * 0.14f).coerceIn(0.14f, 0.45f)) * alpha
            val shadowCenter = Offset(
                centerX + elevation * squareSize * 0.05f,
                topLeft.y + squareSize * 0.89f + elevation * squareSize * 0.07f
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha),
                        Color.Black.copy(alpha = shadowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = shadowCenter,
                    radius = shadowWidth * 0.56f
                ),
                topLeft = Offset(
                    shadowCenter.x - shadowWidth / 2f,
                    shadowCenter.y - shadowHeight / 2f
                ),
                size = Size(shadowWidth, shadowHeight)
            )

            // Draw crisp 3D piece slightly oversized (1.04x) so it fills the square with rich presence
            val drawDim = scaledSize * 1.04f
            val dstLeft = (centerX - drawDim / 2f).roundToInt()
            val dstTop = (centerY - drawDim / 2f - squareSize * 0.05f - liftY).roundToInt()
            val dstPx = drawDim.roundToInt().coerceAtLeast(1)

            drawImage(
                image = bitmap,
                dstOffset = IntOffset(dstLeft, dstTop),
                dstSize = IntSize(dstPx, dstPx),
                alpha = alpha,
                filterQuality = FilterQuality.High
            )
            return
        }
    }

    // Fallback 2D vector styles (Classic / Modern / Royal Gold 2D)
    val adjustedTopLeft = Offset(
        centerX - scaledSize / 2f,
        centerY - scaledSize / 2f - liftY
    )
    drawVectorChessPiece(
        piece = piece,
        style = style,
        topLeft = adjustedTopLeft,
        squareSize = scaledSize
    )
}

/**
 * Custom vector Staunton/Modern/Royal chess piece renderer drawn smoothly at 60 FPS on Canvas.
 */
fun DrawScope.drawVectorChessPiece(
    piece: ChessPiece,
    style: PieceStyle,
    topLeft: Offset,
    squareSize: Float
) {
    val isWhite = piece.color == PieceColor.WHITE
    val fillPrimary = when (style) {
        PieceStyle.CLASSIC -> if (isWhite) Color(0xFFFAF9F2) else Color(0xFF1F242D)
        PieceStyle.MODERN -> if (isWhite) Color(0xFFF1F5F9) else Color(0xFF0F172A)
        PieceStyle.ROYAL_GOLD, PieceStyle.ROYAL_3D -> if (isWhite) Color(0xFFFEF3C7) else Color(0xFF271F14)
    }
    val strokeColor = when (style) {
        PieceStyle.CLASSIC -> if (isWhite) Color(0xFF1E293B) else Color(0xFF090D16)
        PieceStyle.MODERN -> if (isWhite) Color(0xFF334155) else Color(0xFF84CC16)
        PieceStyle.ROYAL_GOLD, PieceStyle.ROYAL_3D -> if (isWhite) Color(0xFFB45309) else Color(0xFFF59E0B)
    }
    val detailColor = when (style) {
        PieceStyle.CLASSIC -> if (isWhite) Color(0xFF334155) else Color(0xFFE2E8F0)
        PieceStyle.MODERN -> if (isWhite) Color(0xFF475569) else Color(0xFFBEF264)
        PieceStyle.ROYAL_GOLD, PieceStyle.ROYAL_3D -> if (isWhite) Color(0xFFD97706) else Color(0xFFFBBF24)
    }

    val s = squareSize
    val ox = topLeft.x
    val oy = topLeft.y
    val strokeW = (s * 0.045f).coerceAtLeast(1.4f)
    val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun pt(nx: Float, ny: Float) = Offset(ox + nx * s, oy + ny * s)

    // Subtle ground shadow
    drawOval(
        color = Color(0x33000000),
        topLeft = pt(0.20f, 0.82f),
        size = Size(s * 0.60f, s * 0.11f)
    )

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(ox + 0.25f * s, oy + 0.85f * s)
                lineTo(ox + 0.75f * s, oy + 0.85f * s)
                lineTo(ox + 0.68f * s, oy + 0.72f * s)
                quadraticTo(ox + 0.58f * s, oy + 0.58f * s, ox + 0.57f * s, oy + 0.45f * s)
                lineTo(ox + 0.43f * s, oy + 0.45f * s)
                quadraticTo(ox + 0.42f * s, oy + 0.58f * s, ox + 0.32f * s, oy + 0.72f * s)
                close()
            }
            drawPath(body, fillPrimary, style = Fill)
            drawPath(body, strokeColor, style = outline)
            drawRoundRect(
                color = fillPrimary,
                topLeft = pt(0.36f, 0.41f),
                size = Size(s * 0.28f, s * 0.07f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = pt(0.36f, 0.41f),
                size = Size(s * 0.28f, s * 0.07f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f),
                style = outline
            )
            drawCircle(fillPrimary, radius = s * 0.145f, center = pt(0.50f, 0.29f))
            drawCircle(strokeColor, radius = s * 0.145f, center = pt(0.50f, 0.29f), style = outline)
        }

        PieceType.ROOK -> {
            val rook = Path().apply {
                moveTo(ox + 0.21f * s, oy + 0.86f * s)
                lineTo(ox + 0.79f * s, oy + 0.86f * s)
                lineTo(ox + 0.75f * s, oy + 0.75f * s)
                lineTo(ox + 0.68f * s, oy + 0.72f * s)
                lineTo(ox + 0.68f * s, oy + 0.38f * s)
                lineTo(ox + 0.76f * s, oy + 0.32f * s)
                lineTo(ox + 0.76f * s, oy + 0.17f * s)
                lineTo(ox + 0.64f * s, oy + 0.17f * s)
                lineTo(ox + 0.64f * s, oy + 0.24f * s)
                lineTo(ox + 0.56f * s, oy + 0.24f * s)
                lineTo(ox + 0.56f * s, oy + 0.17f * s)
                lineTo(ox + 0.44f * s, oy + 0.17f * s)
                lineTo(ox + 0.44f * s, oy + 0.24f * s)
                lineTo(ox + 0.36f * s, oy + 0.24f * s)
                lineTo(ox + 0.36f * s, oy + 0.17f * s)
                lineTo(ox + 0.24f * s, oy + 0.17f * s)
                lineTo(ox + 0.24f * s, oy + 0.32f * s)
                lineTo(ox + 0.32f * s, oy + 0.38f * s)
                lineTo(ox + 0.32f * s, oy + 0.72f * s)
                lineTo(ox + 0.25f * s, oy + 0.75f * s)
                close()
            }
            drawPath(rook, fillPrimary, style = Fill)
            drawPath(rook, strokeColor, style = outline)
            drawLine(detailColor, pt(0.32f, 0.38f), pt(0.68f, 0.38f), strokeWidth = strokeW * 0.85f)
            drawLine(detailColor, pt(0.30f, 0.73f), pt(0.70f, 0.73f), strokeWidth = strokeW * 0.85f)
        }

        PieceType.KNIGHT -> {
            val knight = Path().apply {
                moveTo(ox + 0.22f * s, oy + 0.86f * s)
                lineTo(ox + 0.79f * s, oy + 0.86f * s)
                lineTo(ox + 0.76f * s, oy + 0.74f * s)
                cubicTo(
                    ox + 0.74f * s, oy + 0.46f * s,
                    ox + 0.68f * s, oy + 0.24f * s,
                    ox + 0.47f * s, oy + 0.18f * s
                )
                lineTo(ox + 0.42f * s, oy + 0.12f * s)
                lineTo(ox + 0.38f * s, oy + 0.21f * s)
                cubicTo(
                    ox + 0.28f * s, oy + 0.26f * s,
                    ox + 0.20f * s, oy + 0.38f * s,
                    ox + 0.22f * s, oy + 0.49f * s
                )
                lineTo(ox + 0.34f * s, oy + 0.51f * s)
                lineTo(ox + 0.44f * s, oy + 0.44f * s)
                cubicTo(
                    ox + 0.44f * s, oy + 0.56f * s,
                    ox + 0.31f * s, oy + 0.66f * s,
                    ox + 0.26f * s, oy + 0.75f * s
                )
                close()
            }
            drawPath(knight, fillPrimary, style = Fill)
            drawPath(knight, strokeColor, style = outline)
            drawCircle(detailColor, radius = s * 0.032f, center = pt(0.39f, 0.32f))
            drawLine(detailColor, pt(0.56f, 0.30f), pt(0.65f, 0.66f), strokeWidth = strokeW * 0.75f, cap = StrokeCap.Round)
        }

        PieceType.BISHOP -> {
            val bishop = Path().apply {
                moveTo(ox + 0.21f * s, oy + 0.86f * s)
                lineTo(ox + 0.79f * s, oy + 0.86f * s)
                lineTo(ox + 0.72f * s, oy + 0.74f * s)
                lineTo(ox + 0.62f * s, oy + 0.64f * s)
                cubicTo(
                    ox + 0.72f * s, oy + 0.50f * s,
                    ox + 0.66f * s, oy + 0.28f * s,
                    ox + 0.50f * s, oy + 0.20f * s
                )
                cubicTo(
                    ox + 0.34f * s, oy + 0.28f * s,
                    ox + 0.28f * s, oy + 0.50f * s,
                    ox + 0.38f * s, oy + 0.64f * s
                )
                lineTo(ox + 0.28f * s, oy + 0.74f * s)
                close()
            }
            drawPath(bishop, fillPrimary, style = Fill)
            drawPath(bishop, strokeColor, style = outline)
            drawCircle(fillPrimary, radius = s * 0.06f, center = pt(0.50f, 0.15f))
            drawCircle(strokeColor, radius = s * 0.06f, center = pt(0.50f, 0.15f), style = outline)
            drawLine(detailColor, pt(0.50f, 0.33f), pt(0.50f, 0.51f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
            drawLine(detailColor, pt(0.42f, 0.42f), pt(0.58f, 0.42f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
            drawLine(detailColor, pt(0.35f, 0.66f), pt(0.65f, 0.66f), strokeWidth = strokeW * 0.8f)
        }

        PieceType.QUEEN -> {
            val queen = Path().apply {
                moveTo(ox + 0.22f * s, oy + 0.86f * s)
                lineTo(ox + 0.78f * s, oy + 0.86f * s)
                lineTo(ox + 0.74f * s, oy + 0.73f * s)
                lineTo(ox + 0.83f * s, oy + 0.31f * s)
                lineTo(ox + 0.66f * s, oy + 0.53f * s)
                lineTo(ox + 0.66f * s, oy + 0.24f * s)
                lineTo(ox + 0.55f * s, oy + 0.49f * s)
                lineTo(ox + 0.50f * s, oy + 0.20f * s)
                lineTo(ox + 0.45f * s, oy + 0.49f * s)
                lineTo(ox + 0.34f * s, oy + 0.24f * s)
                lineTo(ox + 0.34f * s, oy + 0.53f * s)
                lineTo(ox + 0.17f * s, oy + 0.31f * s)
                lineTo(ox + 0.26f * s, oy + 0.73f * s)
                close()
            }
            drawPath(queen, fillPrimary, style = Fill)
            drawPath(queen, strokeColor, style = outline)
            val pearls = listOf(pt(0.17f, 0.28f), pt(0.34f, 0.21f), pt(0.50f, 0.17f), pt(0.66f, 0.21f), pt(0.83f, 0.28f))
            pearls.forEach { p ->
                drawCircle(fillPrimary, radius = s * 0.042f, center = p)
                drawCircle(strokeColor, radius = s * 0.042f, center = p, style = outline)
            }
            drawLine(detailColor, pt(0.28f, 0.74f), pt(0.72f, 0.74f), strokeWidth = strokeW * 0.85f)
        }

        PieceType.KING -> {
            drawLine(strokeColor, pt(0.50f, 0.10f), pt(0.50f, 0.29f), strokeWidth = strokeW * 1.4f, cap = StrokeCap.Round)
            drawLine(strokeColor, pt(0.41f, 0.17f), pt(0.59f, 0.17f), strokeWidth = strokeW * 1.4f, cap = StrokeCap.Round)
            val king = Path().apply {
                moveTo(ox + 0.22f * s, oy + 0.86f * s)
                lineTo(ox + 0.78f * s, oy + 0.86f * s)
                lineTo(ox + 0.74f * s, oy + 0.72f * s)
                cubicTo(
                    ox + 0.88f * s, oy + 0.50f * s,
                    ox + 0.80f * s, oy + 0.28f * s,
                    ox + 0.58f * s, oy + 0.34f * s
                )
                lineTo(ox + 0.50f * s, oy + 0.27f * s)
                lineTo(ox + 0.42f * s, oy + 0.34f * s)
                cubicTo(
                    ox + 0.20f * s, oy + 0.28f * s,
                    ox + 0.12f * s, oy + 0.50f * s,
                    ox + 0.26f * s, oy + 0.72f * s
                )
                close()
            }
            drawPath(king, fillPrimary, style = Fill)
            drawPath(king, strokeColor, style = outline)
            drawLine(detailColor, pt(0.50f, 0.34f), pt(0.50f, 0.68f), strokeWidth = strokeW * 0.85f)
            drawLine(detailColor, pt(0.28f, 0.72f), pt(0.72f, 0.72f), strokeWidth = strokeW * 0.9f)
        }
    }
}
