package com.example.chess.engine

import kotlin.math.abs

const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

data class ChessPosition(
    val board: List<ChessPiece?>,
    val turn: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
) {
    fun pieceAt(square: Square): ChessPiece? =
        if (square.isValid()) board[square.index] else null

    fun pieceAt(rank: Int, file: Int): ChessPiece? =
        if (rank in 0..7 && file in 0..7) board[rank * 8 + file] else null

    /** Position key used for threefold repetition (ignores halfmove/fullmove clocks). */
    fun repetitionKey(): String {
        val sb = StringBuilder(72)
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[rank * 8 + file]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.type.toFenChar(p.color))
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ')
        sb.append(castlingRights.toFen())
        sb.append(' ')
        sb.append(enPassantTarget?.toAlgebraic() ?: "-")
        return sb.toString()
    }

    fun toFen(): String = "${repetitionKey()} $halfMoveClock $fullMoveNumber"
}

/**
 * Complete, stateless FIDE-compliant Chess Rules Engine.
 * Supports full legal move generation, castling, en passant, promotions, check/checkmate/stalemate,
 * threefold repetition, 50-move rule, insufficient material, SAN/UCI notation, FEN and PGN import/export.
 */
object ChessEngine {

    fun initialPosition(): ChessPosition = parseFen(INITIAL_FEN)!!

    fun parseFen(fen: String): ChessPosition? {
        val parts = fen.trim().split(Regex("\\s+"))
        if (parts.size < 4) return null
        val rows = parts[0].split('/')
        if (rows.size != 8) return null

        val board = MutableList<ChessPiece?>(64) { null }
        for (fenRowIdx in 0..7) {
            val rank = 7 - fenRowIdx
            var file = 0
            for (ch in rows[fenRowIdx]) {
                if (ch in '1'..'8') {
                    file += (ch - '0')
                } else {
                    val parsed = PieceType.fromFenChar(ch) ?: return null
                    if (file > 7) return null
                    board[rank * 8 + file] = ChessPiece(parsed.first, parsed.second)
                    file++
                }
            }
            if (file != 8) return null
        }

        val whiteKings = board.count { it?.color == PieceColor.WHITE && it.type == PieceType.KING }
        val blackKings = board.count { it?.color == PieceColor.BLACK && it.type == PieceType.KING }
        if (whiteKings != 1 || blackKings != 1) return null

        // Pawns cannot legally occupy rank 1 (index 0..7) or rank 8 (index 56..63)
        for (file in 0..7) {
            if (board[file]?.type == PieceType.PAWN) return null
            if (board[56 + file]?.type == PieceType.PAWN) return null
        }

        val turn = when (parts[1]) {
            "w" -> PieceColor.WHITE
            "b" -> PieceColor.BLACK
            else -> return null
        }
        val castling = CastlingRights.fromFen(parts[2])
        val enPassant = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
        if (parts[3] != "-" && enPassant == null) return null
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

        val pos = ChessPosition(
            board = board,
            turn = turn,
            castlingRights = castling,
            enPassantTarget = enPassant,
            halfMoveClock = halfMove.coerceAtLeast(0),
            fullMoveNumber = fullMove.coerceAtLeast(1)
        )
        // Side NOT to move cannot already be in check (would allow king capture)
        if (isInCheck(pos, turn.opposite())) return null
        return pos
    }

    fun findKing(position: ChessPosition, color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = position.board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun isSquareAttacked(position: ChessPosition, square: Square, byColor: PieceColor): Boolean {
        val r = square.rank
        val f = square.file

        // 1. Pawn attacks
        val pawnSourceRank = if (byColor == PieceColor.WHITE) r - 1 else r + 1
        if (pawnSourceRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = f + df
                if (pf in 0..7) {
                    val p = position.pieceAt(pawnSourceRank, pf)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // 2. Knight attacks
        for (d in KNIGHT_OFFSETS) {
            val nr = r + d[0]
            val nf = f + d[1]
            if (nr in 0..7 && nf in 0..7) {
                val p = position.pieceAt(nr, nf)
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // 3. King attacks
        for (dr in -1..1) {
            for (df in -1..1) {
                if (dr == 0 && df == 0) continue
                val kr = r + dr
                val kf = f + df
                if (kr in 0..7 && kf in 0..7) {
                    val p = position.pieceAt(kr, kf)
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // 4. Orthogonal sliding (Rook / Queen)
        for (d in ORTHO_DIRS) {
            var cr = r + d[0]
            var cf = f + d[1]
            while (cr in 0..7 && cf in 0..7) {
                val p = position.pieceAt(cr, cf)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                cr += d[0]
                cf += d[1]
            }
        }

        // 5. Diagonal sliding (Bishop / Queen)
        for (d in DIAG_DIRS) {
            var cr = r + d[0]
            var cf = f + d[1]
            while (cr in 0..7 && cf in 0..7) {
                val p = position.pieceAt(cr, cf)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                cr += d[0]
                cf += d[1]
            }
        }

        return false
    }

    fun isInCheck(position: ChessPosition, color: PieceColor = position.turn): Boolean {
        val kingSq = findKing(position, color) ?: return false
        return isSquareAttacked(position, kingSq, color.opposite())
    }

    fun generateLegalMoves(position: ChessPosition): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(position)
        val mover = position.turn
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            // Never allow king capture
            if (move.capturedPiece?.type == PieceType.KING) continue
            val next = applyMoveUnchecked(position, move)
            if (!isInCheck(next, mover)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun legalMovesFrom(position: ChessPosition, from: Square): List<ChessMove> {
        val p = position.pieceAt(from) ?: return emptyList()
        if (p.color != position.turn) return emptyList()
        return generateLegalMoves(position).filter { it.from == from }
    }

    private fun generatePseudoLegalMoves(position: ChessPosition): List<ChessMove> {
        val moves = ArrayList<ChessMove>(40)
        val turn = position.turn
        val opp = turn.opposite()

        for (idx in 0 until 64) {
            val piece = position.board[idx] ?: continue
            if (piece.color != turn) continue
            val from = Square.fromIndex(idx)

            when (piece.type) {
                PieceType.PAWN -> generatePawnMoves(position, from, turn, moves)
                PieceType.KNIGHT -> {
                    for (d in KNIGHT_OFFSETS) {
                        val nr = from.rank + d[0]
                        val nf = from.file + d[1]
                        if (nr in 0..7 && nf in 0..7) {
                            val target = position.pieceAt(nr, nf)
                            if (target == null || target.color == opp) {
                                moves.add(ChessMove(from, Square(nr, nf), capturedPiece = target))
                            }
                        }
                    }
                }
                PieceType.BISHOP -> generateSlidingMoves(position, from, turn, DIAG_DIRS, moves)
                PieceType.ROOK -> generateSlidingMoves(position, from, turn, ORTHO_DIRS, moves)
                PieceType.QUEEN -> {
                    generateSlidingMoves(position, from, turn, DIAG_DIRS, moves)
                    generateSlidingMoves(position, from, turn, ORTHO_DIRS, moves)
                }
                PieceType.KING -> generateKingMoves(position, from, turn, moves)
            }
        }
        return moves
    }

    private fun generatePawnMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0
        val opp = color.opposite()

        val oneForwardRank = from.rank + dir
        if (oneForwardRank in 0..7 && position.pieceAt(oneForwardRank, from.file) == null) {
            val to = Square(oneForwardRank, from.file)
            if (oneForwardRank == promoRank) {
                for (promo in PROMOTION_PIECES) {
                    out.add(ChessMove(from, to, promotion = promo))
                }
            } else {
                out.add(ChessMove(from, to))
                // Two-square advance from starting rank
                val twoForwardRank = from.rank + dir * 2
                if (from.rank == startRank && position.pieceAt(twoForwardRank, from.file) == null) {
                    out.add(ChessMove(from, Square(twoForwardRank, from.file)))
                }
            }
        }

        // Diagonal captures & En Passant
        for (df in intArrayOf(-1, 1)) {
            val nf = from.file + df
            if (nf !in 0..7 || oneForwardRank !in 0..7) continue
            val to = Square(oneForwardRank, nf)
            val target = position.pieceAt(to)
            if (target != null && target.color == opp) {
                if (oneForwardRank == promoRank) {
                    for (promo in PROMOTION_PIECES) {
                        out.add(ChessMove(from, to, promotion = promo, capturedPiece = target))
                    }
                } else {
                    out.add(ChessMove(from, to, capturedPiece = target))
                }
            } else if (position.enPassantTarget == to) {
                val epCaptured = position.pieceAt(from.rank, nf)
                if (epCaptured != null && epCaptured.color == opp && epCaptured.type == PieceType.PAWN) {
                    out.add(ChessMove(from, to, isEnPassant = true, capturedPiece = epCaptured))
                }
            }
        }
    }

    private fun generateSlidingMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        val opp = color.opposite()
        for (d in dirs) {
            var r = from.rank + d[0]
            var f = from.file + d[1]
            while (r in 0..7 && f in 0..7) {
                val target = position.pieceAt(r, f)
                if (target == null) {
                    out.add(ChessMove(from, Square(r, f)))
                } else {
                    if (target.color == opp) {
                        out.add(ChessMove(from, Square(r, f), capturedPiece = target))
                    }
                    break
                }
                r += d[0]
                f += d[1]
            }
        }
    }

    private fun generateKingMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val opp = color.opposite()
        for (dr in -1..1) {
            for (df in -1..1) {
                if (dr == 0 && df == 0) continue
                val nr = from.rank + dr
                val nf = from.file + df
                if (nr in 0..7 && nf in 0..7) {
                    val target = position.pieceAt(nr, nf)
                    if (target == null || target.color == opp) {
                        out.add(ChessMove(from, Square(nr, nf), capturedPiece = target))
                    }
                }
            }
        }

        // Castling validation (king unmoved, rook present, empty path, not in check, transit/dest not attacked)
        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (from.rank == homeRank && from.file == 4 && !isSquareAttacked(position, from, opp)) {
            val canKingside = if (color == PieceColor.WHITE) position.castlingRights.whiteKingside else position.castlingRights.blackKingside
            val canQueenside = if (color == PieceColor.WHITE) position.castlingRights.whiteQueenside else position.castlingRights.blackQueenside

            if (canKingside) {
                val rook = position.pieceAt(homeRank, 7)
                val fSq = Square(homeRank, 5)
                val gSq = Square(homeRank, 6)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    position.pieceAt(fSq) == null && position.pieceAt(gSq) == null &&
                    !isSquareAttacked(position, fSq, opp) && !isSquareAttacked(position, gSq, opp)
                ) {
                    out.add(ChessMove(from, gSq, isCastleKingside = true))
                }
            }

            if (canQueenside) {
                val rook = position.pieceAt(homeRank, 0)
                val bSq = Square(homeRank, 1)
                val cSq = Square(homeRank, 2)
                val dSq = Square(homeRank, 3)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    position.pieceAt(bSq) == null && position.pieceAt(cSq) == null && position.pieceAt(dSq) == null &&
                    !isSquareAttacked(position, dSq, opp) && !isSquareAttacked(position, cSq, opp)
                ) {
                    out.add(ChessMove(from, cSq, isCastleQueenside = true))
                }
            }
        }
    }

    fun applyMoveUnchecked(position: ChessPosition, move: ChessMove): ChessPosition {
        val nextBoard = position.board.toMutableList()
        val movingPiece = nextBoard[move.from.index]
            ?: error("No piece at ${move.from.toAlgebraic()}")

        nextBoard[move.from.index] = null

        if (move.isEnPassant) {
            val capturedPawnSq = Square(move.from.rank, move.to.file)
            nextBoard[capturedPawnSq.index] = null
        }

        val placedPiece = if (move.promotion != null) {
            ChessPiece(movingPiece.color, move.promotion)
        } else {
            movingPiece
        }
        nextBoard[move.to.index] = placedPiece

        if (move.isCastleKingside) {
            val r = move.from.rank
            nextBoard[r * 8 + 5] = nextBoard[r * 8 + 7]
            nextBoard[r * 8 + 7] = null
        } else if (move.isCastleQueenside) {
            val r = move.from.rank
            nextBoard[r * 8 + 3] = nextBoard[r * 8 + 0]
            nextBoard[r * 8 + 0] = null
        }

        // Update castling rights when king or rook moves OR rook is captured on its home corner
        var wk = position.castlingRights.whiteKingside
        var wq = position.castlingRights.whiteQueenside
        var bk = position.castlingRights.blackKingside
        var bq = position.castlingRights.blackQueenside

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == PieceColor.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) wk = false
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) wq = false
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) bk = false
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) bq = false

        // En passant target square on 2-rank pawn advance
        val nextEp = if (movingPiece.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2) {
            Square((move.from.rank + move.to.rank) / 2, move.from.file)
        } else {
            null
        }

        val isCapture = move.capturedPiece != null || move.isEnPassant
        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || isCapture) 0 else position.halfMoveClock + 1
        val nextFullMove = if (position.turn == PieceColor.BLACK) position.fullMoveNumber + 1 else position.fullMoveNumber

        return ChessPosition(
            board = nextBoard,
            turn = position.turn.opposite(),
            castlingRights = CastlingRights(wk, wq, bk, bq),
            enPassantTarget = nextEp,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove
        )
    }

    /** Validates legality, applies move, and returns updated position + SAN notation, or null if illegal. */
    fun makeMove(
        position: ChessPosition,
        from: Square,
        to: Square,
        promotion: PieceType? = null
    ): Pair<ChessPosition, MoveRecord>? {
        val legalMoves = generateLegalMoves(position)
        val matched = legalMoves.firstOrNull { m ->
            m.from == from && m.to == to && (m.promotion == promotion || (m.promotion != null && promotion == null && m.promotion == PieceType.QUEEN))
        } ?: return null

        val nextPos = applyMoveUnchecked(position, matched)
        val san = buildSan(position, matched, legalMoves, nextPos)
        val record = MoveRecord(
            move = matched,
            san = san,
            uci = matched.toUci(),
            fenAfter = nextPos.toFen(),
            moveNumber = position.fullMoveNumber,
            moverColor = position.turn
        )
        return nextPos to record
    }

    fun makeMoveUci(position: ChessPosition, uci: String): Pair<ChessPosition, MoveRecord>? {
        val cleaned = uci.trim().lowercase()
        if (cleaned.length < 4 || cleaned.length > 5) return null
        val from = Square.fromAlgebraic(cleaned.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(cleaned.substring(2, 4)) ?: return null
        val promo = if (cleaned.length == 5) PieceType.fromUciPromotion(cleaned[4]) else null
        return makeMove(position, from, to, promo)
    }

    fun isPromotionRequired(position: ChessPosition, from: Square, to: Square): Boolean {
        val piece = position.pieceAt(from) ?: return false
        if (piece.type != PieceType.PAWN || piece.color != position.turn) return false
        val targetRank = if (piece.color == PieceColor.WHITE) 7 else 0
        if (to.rank != targetRank) return false
        return generateLegalMoves(position).any { it.from == from && it.to == to && it.promotion != null }
    }

    fun evaluateGameStatus(
        position: ChessPosition,
        positionHistoryKeys: List<String> = emptyList()
    ): GameStatus {
        val legalMoves = generateLegalMoves(position)
        if (legalMoves.isEmpty()) {
            return if (isInCheck(position, position.turn)) {
                if (position.turn == PieceColor.WHITE) {
                    GameStatus.CHECKMATE_BLACK_WINS
                } else {
                    GameStatus.CHECKMATE_WHITE_WINS
                }
            } else {
                GameStatus.STALEMATE
            }
        }

        if (isInsufficientMaterial(position)) {
            return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        }

        if (position.halfMoveClock >= 100) {
            return GameStatus.DRAW_FIFTY_MOVE_RULE
        }

        val currentKey = position.repetitionKey()
        if (positionHistoryKeys.count { it == currentKey } >= 3) {
            return GameStatus.DRAW_THREEFOLD_REPETITION
        }

        return GameStatus.IN_PROGRESS
    }

    fun isInsufficientMaterial(position: ChessPosition): Boolean {
        val minorWhite = mutableListOf<Pair<PieceType, Square>>()
        val minorBlack = mutableListOf<Pair<PieceType, Square>>()
        for (i in 0 until 64) {
            val p = position.board[i] ?: continue
            when (p.type) {
                PieceType.KING -> Unit
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.BISHOP, PieceType.KNIGHT -> {
                    val sq = Square.fromIndex(i)
                    if (p.color == PieceColor.WHITE) minorWhite.add(p.type to sq)
                    else minorBlack.add(p.type to sq)
                }
            }
        }
        val totalMinors = minorWhite.size + minorBlack.size
        // K vs K, K+B vs K, K+N vs K
        if (totalMinors <= 1) return true
        // K+B vs K+B on same-colored squares
        if (minorWhite.size == 1 && minorBlack.size == 1 &&
            minorWhite[0].first == PieceType.BISHOP && minorBlack[0].first == PieceType.BISHOP
        ) {
            val wColor = (minorWhite[0].second.rank + minorWhite[0].second.file) % 2
            val bColor = (minorBlack[0].second.rank + minorBlack[0].second.file) % 2
            if (wColor == bColor) return true
        }
        return false
    }

    private fun buildSan(
        before: ChessPosition,
        move: ChessMove,
        allLegalBefore: List<ChessMove>,
        after: ChessPosition
    ): String {
        val sb = StringBuilder()
        if (move.isCastleKingside) {
            sb.append("O-O")
        } else if (move.isCastleQueenside) {
            sb.append("O-O-O")
        } else {
            val piece = before.pieceAt(move.from)!!
            val isCapture = move.capturedPiece != null || move.isEnPassant
            if (piece.type == PieceType.PAWN) {
                if (isCapture) {
                    sb.append('a' + move.from.file)
                    sb.append('x')
                }
                sb.append(move.to.toAlgebraic())
                if (move.promotion != null) {
                    sb.append('=').append(move.promotion.symbol)
                }
            } else {
                sb.append(piece.type.symbol)
                val ambiguous = allLegalBefore.filter { other ->
                    other.from != move.from &&
                        other.to == move.to &&
                        before.pieceAt(other.from)?.type == piece.type
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from.file == move.from.file }
                    val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                    if (!sameFile) {
                        sb.append('a' + move.from.file)
                    } else if (!sameRank) {
                        sb.append(move.from.rank + 1)
                    } else {
                        sb.append(move.from.toAlgebraic())
                    }
                }
                if (isCapture) sb.append('x')
                sb.append(move.to.toAlgebraic())
            }
        }

        val oppLegal = generateLegalMoves(after)
        val inCheck = isInCheck(after, after.turn)
        if (inCheck) {
            sb.append(if (oppLegal.isEmpty()) '#' else '+')
        }
        return sb.toString()
    }

    fun buildPgn(
        moves: List<MoveRecord>,
        whiteName: String = "White",
        blackName: String = "Black",
        status: GameStatus = GameStatus.IN_PROGRESS,
        event: String = "ChessArena365 Match",
        startFen: String = INITIAL_FEN
    ): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"$event\"]")
        sb.appendLine("[Site \"ChessArena365\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        sb.appendLine("[Result \"${status.pgnResultToken()}\"]")
        if (startFen != INITIAL_FEN) {
            sb.appendLine("[SetUp \"1\"]")
            sb.appendLine("[FEN \"$startFen\"]")
        }
        sb.appendLine()

        val moveText = StringBuilder()
        for (rec in moves) {
            if (rec.moverColor == PieceColor.WHITE) {
                moveText.append("${rec.moveNumber}. ${rec.san} ")
            } else {
                if (moveText.isEmpty()) {
                    moveText.append("${rec.moveNumber}... ")
                }
                moveText.append("${rec.san} ")
            }
        }
        moveText.append(status.pgnResultToken())
        sb.append(moveText.toString().trim())
        return sb.toString()
    }

    fun extractStartFenFromPgn(pgn: String): String {
        val fenRegex = Regex("""\[FEN\s+"([^"]+)"\]""")
        return fenRegex.find(pgn)?.groupValues?.getOrNull(1) ?: INITIAL_FEN
    }

    /** Parses a PGN string into a list of MoveRecords starting from standard or embedded FEN. */
    fun importPgn(pgn: String): Pair<ChessPosition, List<MoveRecord>>? {
        val startFen = extractStartFenFromPgn(pgn)
        var pos = parseFen(startFen) ?: return null

        // Strip tag headers, comments {}, variations (), and move numbers
        val body = pgn
            .replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(Regex("""\{[^}]*\}"""), " ")
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\$\d+"""), " ")
            .trim()

        val tokens = body.split(Regex("\\s+")).filter { token ->
            token.isNotBlank() &&
                !token.matches(Regex("""\d+\.+""")) &&
                token !in setOf("1-0", "0-1", "1/2-1/2", "*")
        }

        val records = mutableListOf<MoveRecord>()
        for (rawToken in tokens) {
            val cleanSan = rawToken.replace("+", "").replace("#", "").replace("!", "").replace("?", "")
            val legalMoves = generateLegalMoves(pos)
            var matchedPair: Pair<ChessPosition, MoveRecord>? = null

            for (candidate in legalMoves) {
                val after = applyMoveUnchecked(pos, candidate)
                val generatedSan = buildSan(pos, candidate, legalMoves, after)
                    .replace("+", "").replace("#", "")
                if (generatedSan == cleanSan || candidate.toUci() == cleanSan.lowercase()) {
                    val fullSan = buildSan(pos, candidate, legalMoves, after)
                    matchedPair = after to MoveRecord(
                        move = candidate,
                        san = fullSan,
                        uci = candidate.toUci(),
                        fenAfter = after.toFen(),
                        moveNumber = pos.fullMoveNumber,
                        moverColor = pos.turn
                    )
                    break
                }
            }
            if (matchedPair == null) return null
            pos = matchedPair.first
            records.add(matchedPair.second)
        }
        return pos to records
    }

    fun calculateCapturedPieces(position: ChessPosition): Pair<List<PieceType>, List<PieceType>> {
        val initialCounts = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        val whiteOnBoard = mutableMapOf<PieceType, Int>()
        val blackOnBoard = mutableMapOf<PieceType, Int>()

        for (p in position.board) {
            if (p == null || p.type == PieceType.KING) continue
            if (p.color == PieceColor.WHITE) {
                whiteOnBoard[p.type] = (whiteOnBoard[p.type] ?: 0) + 1
            } else {
                blackOnBoard[p.type] = (blackOnBoard[p.type] ?: 0) + 1
            }
        }

        // Pieces captured BY White are missing Black pieces; captured BY Black are missing White pieces
        val capturedByWhite = mutableListOf<PieceType>()
        val capturedByBlack = mutableListOf<PieceType>()
        for ((type, startCount) in initialCounts) {
            val missingBlack = (startCount - (blackOnBoard[type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { capturedByWhite.add(type) }
            val missingWhite = (startCount - (whiteOnBoard[type] ?: 0)).coerceAtLeast(0)
            repeat(missingWhite) { capturedByBlack.add(type) }
        }
        return capturedByWhite to capturedByBlack
    }

    fun materialBalanceForWhite(position: ChessPosition): Int {
        var score = 0
        for (p in position.board) {
            if (p == null || p.type == PieceType.KING) continue
            val pts = when (p.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
            score += if (p.color == PieceColor.WHITE) pts else -pts
        }
        return score
    }

    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(-2, 1), intArrayOf(-2, -1),
        intArrayOf(1, 2), intArrayOf(1, -2), intArrayOf(-1, 2), intArrayOf(-1, -2)
    )
    private val ORTHO_DIRS = arrayOf(
        intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1)
    )
    private val DIAG_DIRS = arrayOf(
        intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1)
    )
    private val PROMOTION_PIECES = listOf(
        PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT
    )
}
