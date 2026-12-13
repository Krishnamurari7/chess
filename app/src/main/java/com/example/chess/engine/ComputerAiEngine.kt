package com.example.chess.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.random.Random

/**
 * Local Offline Chess Engine using Negamax + Alpha-Beta Pruning + Quiescence Search
 * + MVV-LVA Move Ordering + Piece-Square Tables.
 * Runs entirely offline on Dispatchers.Default with cooperative coroutine cancellation.
 */
object ComputerAiEngine {

    const val ENGINE_LABEL = "Local Alpha-Beta Engine (Offline)"
    private const val INF = 1_000_000
    private const val MATE_SCORE = 900_000

    suspend fun findBestMove(
        position: ChessPosition,
        difficulty: DifficultyLevel,
        timeLimitMs: Long = 1_800L
    ): ChessMove? = withContext(Dispatchers.Default) {
        val legalMoves = ChessEngine.generateLegalMoves(position)
        if (legalMoves.isEmpty()) return@withContext null
        if (legalMoves.size == 1) return@withContext legalMoves.first()

        val deadline = System.currentTimeMillis() + timeLimitMs
        val ordered = orderMoves(position, legalMoves)
        val scoredMoves = mutableListOf<Pair<ChessMove, Int>>()
        var lastCompletedScores: List<Pair<ChessMove, Int>> = emptyList()

        val targetDepth = difficulty.searchDepth
        var bestMove = ordered.first()

        // Iterative deepening from depth 1 up to targetDepth so cancellation/timeouts still yield a strong move
        for (depth in 1..targetDepth) {
            if (!currentCoroutineContext().isActive) return@withContext null
            scoredMoves.clear()
            var alpha = -INF
            val beta = INF
            var currentBest = ordered.first()
            var currentBestScore = -INF

            val searchList = if (depth > 1) {
                listOf(bestMove) + ordered.filter { it != bestMove }
            } else {
                ordered
            }

            var completedDepth = true
            for (move in searchList) {
                if (!currentCoroutineContext().isActive) return@withContext null
                if (depth > 1 && System.currentTimeMillis() > deadline) {
                    completedDepth = false
                    break
                }
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val score = -negamax(next, depth - 1, -beta, -alpha, deadline, 1)
                scoredMoves.add(move to score)
                if (score > currentBestScore) {
                    currentBestScore = score
                    currentBest = move
                }
                alpha = max(alpha, score)
            }

            if (completedDepth || depth == 1) {
                bestMove = currentBest
                lastCompletedScores = scoredMoves.toList()
            }
            if (currentBestScore >= MATE_SCORE - 50) break
        }

        // Apply controlled human-like imprecision for Beginner / Easy / Intermediate using only complete search depths
        if (difficulty.randomnessCentipawns > 0 && lastCompletedScores.isNotEmpty()) {
            val topScore = lastCompletedScores.maxOf { it.second }
            val candidates = lastCompletedScores.filter { it.second >= topScore - difficulty.randomnessCentipawns }
            if (candidates.isNotEmpty()) {
                return@withContext candidates[Random.nextInt(candidates.size)].first
            }
        }

        bestMove
    }

    private suspend fun negamax(
        position: ChessPosition,
        depth: Int,
        alphaInit: Int,
        beta: Int,
        deadline: Long,
        ply: Int
    ): Int {
        if (!currentCoroutineContext().isActive) return 0
        if (depth >= 2 && System.currentTimeMillis() > deadline) {
            return evaluate(position)
        }

        val legalMoves = ChessEngine.generateLegalMoves(position)
        if (legalMoves.isEmpty()) {
            return if (ChessEngine.isInCheck(position, position.turn)) {
                -MATE_SCORE + ply
            } else {
                0 // Stalemate
            }
        }

        if (position.halfMoveClock >= 100 || ChessEngine.isInsufficientMaterial(position)) {
            return 0
        }

        if (depth <= 0) {
            return quiescence(position, alphaInit, beta, 3, deadline)
        }

        var alpha = alphaInit
        val ordered = orderMoves(position, legalMoves)
        for (move in ordered) {
            val next = ChessEngine.applyMoveUnchecked(position, move)
            val score = -negamax(next, depth - 1, -beta, -alpha, deadline, ply + 1)
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun quiescence(
        position: ChessPosition,
        alphaInit: Int,
        beta: Int,
        maxPlies: Int,
        deadline: Long
    ): Int {
        val standPat = evaluate(position)
        if (standPat >= beta) return beta
        var alpha = max(alphaInit, standPat)
        if (maxPlies <= 0 || System.currentTimeMillis() > deadline) return alpha

        val tacticalMoves = ChessEngine.generateLegalMoves(position)
            .filter { it.capturedPiece != null || it.promotion != null }
            .sortedByDescending { moveScoreGuess(position, it) }

        for (move in tacticalMoves) {
            if (System.currentTimeMillis() > deadline) break
            val next = ChessEngine.applyMoveUnchecked(position, move)
            val score = -quiescence(next, -beta, -alpha, maxPlies - 1, deadline)
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun orderMoves(position: ChessPosition, moves: List<ChessMove>): List<ChessMove> =
        moves.sortedByDescending { moveScoreGuess(position, it) }

    private fun moveScoreGuess(position: ChessPosition, move: ChessMove): Int {
        var score = 0
        val attacker = position.pieceAt(move.from)?.type?.value ?: 0
        val victim = move.capturedPiece?.type?.value ?: 0
        if (victim > 0) {
            score += 10 * victim - attacker // MVV-LVA
        }
        if (move.promotion != null) {
            score += move.promotion.value
        }
        if (move.isCastleKingside || move.isCastleQueenside) {
            score += 60
        }
        return score
    }

    /** Static evaluation from the perspective of position.turn (positive = good for side to move). */
    fun evaluate(position: ChessPosition): Int {
        var whiteScore = 0
        var blackScore = 0
        var whiteBishops = 0
        var blackBishops = 0

        for (idx in 0 until 64) {
            val piece = position.board[idx] ?: continue
            val rank = idx / 8
            val file = idx % 8
            val tableRow = if (piece.color == PieceColor.WHITE) 7 - rank else rank
            val tableIdx = tableRow * 8 + file

            val pst = when (piece.type) {
                PieceType.PAWN -> PAWN_TABLE[tableIdx]
                PieceType.KNIGHT -> KNIGHT_TABLE[tableIdx]
                PieceType.BISHOP -> BISHOP_TABLE[tableIdx]
                PieceType.ROOK -> ROOK_TABLE[tableIdx]
                PieceType.QUEEN -> QUEEN_TABLE[tableIdx]
                PieceType.KING -> KING_MID_TABLE[tableIdx]
            }

            if (piece.color == PieceColor.WHITE) {
                whiteScore += piece.type.value + pst
                if (piece.type == PieceType.BISHOP) whiteBishops++
            } else {
                blackScore += piece.type.value + pst
                if (piece.type == PieceType.BISHOP) blackBishops++
            }
        }

        if (whiteBishops >= 2) whiteScore += 30
        if (blackBishops >= 2) blackScore += 30

        val diff = whiteScore - blackScore
        return if (position.turn == PieceColor.WHITE) diff else -diff
    }

    private val PAWN_TABLE = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 25, 25, 10,  5,  5,
        0,  0,  0, 22, 22,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-20,-20, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val KNIGHT_TABLE = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 10, 15, 15, 10,  0,-30,
        -30,  5, 15, 20, 20, 15,  5,-30,
        -30,  0, 15, 20, 20, 15,  0,-30,
        -30,  5, 10, 15, 15, 10,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    private val BISHOP_TABLE = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5, 10, 10,  5,  0,-10,
        -10,  5,  5, 10, 10,  5,  5,-10,
        -10,  0, 10, 10, 10, 10,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    )

    private val ROOK_TABLE = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        5, 10, 10, 10, 10, 10, 10,  5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        0,  0,  0,  5,  5,  0,  0,  0
    )

    private val QUEEN_TABLE = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -5,  0,  5,  5,  5,  5,  0, -5,
        0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    )

    private val KING_MID_TABLE = intArrayOf(
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        20, 20,  0,  0,  0,  0, 20, 20,
        20, 30, 10,  0,  0, 10, 30, 20
    )
}
