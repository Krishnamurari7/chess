package com.example.chess.engine

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: Char, val value: Int, val displayName: String) {
    PAWN('P', 100, "Pawn"),
    KNIGHT('N', 320, "Knight"),
    BISHOP('B', 330, "Bishop"),
    ROOK('R', 500, "Rook"),
    QUEEN('Q', 900, "Queen"),
    KING('K', 20000, "King");

    fun toFenChar(color: PieceColor): Char =
        if (color == PieceColor.WHITE) symbol.uppercaseChar() else symbol.lowercaseChar()

    companion object {
        fun fromFenChar(c: Char): Pair<PieceColor, PieceType>? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = when (c.uppercaseChar()) {
                'P' -> PAWN
                'N' -> KNIGHT
                'B' -> BISHOP
                'R' -> ROOK
                'Q' -> QUEEN
                'K' -> KING
                else -> return null
            }
            return color to type
        }

        fun fromUciPromotion(c: Char): PieceType? = when (c.lowercaseChar()) {
            'q' -> QUEEN
            'r' -> ROOK
            'b' -> BISHOP
            'n' -> KNIGHT
            else -> null
        }
    }
}

data class ChessPiece(
    val color: PieceColor,
    val type: PieceType
)

/**
 * 0-indexed chess square: rank 0 = rank '1' (White back rank), rank 7 = rank '8' (Black back rank).
 * file 0 = 'a', file 7 = 'h'.
 */
data class Square(val rank: Int, val file: Int) {
    val index: Int get() = rank * 8 + file

    fun isValid(): Boolean = rank in 0..7 && file in 0..7

    fun toAlgebraic(): String = "${('a' + file)}${rank + 1}"

    companion object {
        fun fromAlgebraic(s: String): Square? {
            if (s.length != 2) return null
            val file = s[0].lowercaseChar() - 'a'
            val rank = s[1] - '1'
            if (file !in 0..7 || rank !in 0..7) return null
            return Square(rank, file)
        }

        fun fromIndex(idx: Int): Square = Square(idx / 8, idx % 8)
    }
}

data class CastlingRights(
    val whiteKingside: Boolean = true,
    val whiteQueenside: Boolean = true,
    val blackKingside: Boolean = true,
    val blackQueenside: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingside) sb.append('K')
        if (whiteQueenside) sb.append('Q')
        if (blackKingside) sb.append('k')
        if (blackQueenside) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(s: String): CastlingRights = CastlingRights(
            whiteKingside = 'K' in s,
            whiteQueenside = 'Q' in s,
            blackKingside = 'k' in s,
            blackQueenside = 'q' in s
        )
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val capturedPiece: ChessPiece? = null
) {
    fun toUci(): String {
        val promo = when (promotion) {
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            else -> ""
        }
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

data class MoveRecord(
    val move: ChessMove,
    val san: String,
    val uci: String,
    val fenAfter: String,
    val moveNumber: Int,
    val moverColor: PieceColor
)

enum class GameStatus {
    IN_PROGRESS,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_FIFTY_MOVE_RULE,
    DRAW_THREEFOLD_REPETITION,
    DRAW_AGREEMENT,
    RESIGNATION_WHITE_WINS,
    RESIGNATION_BLACK_WINS,
    TIMEOUT_WHITE_WINS,
    TIMEOUT_BLACK_WINS;

    val isGameOver: Boolean get() = this != IN_PROGRESS

    fun winnerColor(): PieceColor? = when (this) {
        CHECKMATE_WHITE_WINS, RESIGNATION_WHITE_WINS, TIMEOUT_WHITE_WINS -> PieceColor.WHITE
        CHECKMATE_BLACK_WINS, RESIGNATION_BLACK_WINS, TIMEOUT_BLACK_WINS -> PieceColor.BLACK
        else -> null
    }

    fun isDraw(): Boolean = when (this) {
        STALEMATE, DRAW_INSUFFICIENT_MATERIAL, DRAW_FIFTY_MOVE_RULE,
        DRAW_THREEFOLD_REPETITION, DRAW_AGREEMENT -> true
        else -> false
    }

    fun displayTitle(): String = when (this) {
        IN_PROGRESS -> "In Progress"
        CHECKMATE_WHITE_WINS -> "Checkmate • White Wins"
        CHECKMATE_BLACK_WINS -> "Checkmate • Black Wins"
        STALEMATE -> "Draw by Stalemate"
        DRAW_INSUFFICIENT_MATERIAL -> "Draw • Insufficient Material"
        DRAW_FIFTY_MOVE_RULE -> "Draw • 50-Move Rule"
        DRAW_THREEFOLD_REPETITION -> "Draw • Threefold Repetition"
        DRAW_AGREEMENT -> "Draw by Agreement"
        RESIGNATION_WHITE_WINS -> "White Wins by Resignation"
        RESIGNATION_BLACK_WINS -> "Black Wins by Resignation"
        TIMEOUT_WHITE_WINS -> "White Wins on Time"
        TIMEOUT_BLACK_WINS -> "Black Wins on Time"
    }

    fun pgnResultToken(): String = when (this) {
        CHECKMATE_WHITE_WINS, RESIGNATION_WHITE_WINS, TIMEOUT_WHITE_WINS -> "1-0"
        CHECKMATE_BLACK_WINS, RESIGNATION_BLACK_WINS, TIMEOUT_BLACK_WINS -> "0-1"
        IN_PROGRESS -> "*"
        else -> "1/2-1/2"
    }
}

enum class RatingCategory(val displayName: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
    CLASSICAL("Classical"),
    UNLIMITED("Unlimited")
}

enum class TimeControl(
    val key: String,
    val label: String,
    val category: RatingCategory,
    val initialTimeMs: Long,
    val incrementMs: Long
) {
    BULLET_1_0("BULLET_1_0", "1 min", RatingCategory.BULLET, 60_000L, 0L),
    BULLET_2_1("BULLET_2_1", "2 + 1", RatingCategory.BULLET, 120_000L, 1_000L),
    BLITZ_3_0("BLITZ_3_0", "3 min", RatingCategory.BLITZ, 180_000L, 0L),
    BLITZ_3_2("BLITZ_3_2", "3 + 2", RatingCategory.BLITZ, 180_000L, 2_000L),
    BLITZ_5_0("BLITZ_5_0", "5 min", RatingCategory.BLITZ, 300_000L, 0L),
    BLITZ_5_3("BLITZ_5_3", "5 + 3", RatingCategory.BLITZ, 300_000L, 3_000L),
    RAPID_10_0("RAPID_10_0", "10 min", RatingCategory.RAPID, 600_000L, 0L),
    RAPID_15_10("RAPID_15_10", "15 + 10", RatingCategory.RAPID, 900_000L, 10_000L),
    CLASSICAL_30_0("CLASSICAL_30_0", "30 min", RatingCategory.CLASSICAL, 1_800_000L, 0L),
    UNLIMITED("UNLIMITED", "Unlimited", RatingCategory.UNLIMITED, 0L, 0L);

    val isTimed: Boolean get() = initialTimeMs > 0L

    companion object {
        fun fromKey(key: String): TimeControl =
            entries.firstOrNull { it.key == key } ?: BLITZ_5_0
    }
}

enum class DifficultyLevel(
    val key: String,
    val displayName: String,
    val approxElo: Int,
    val searchDepth: Int,
    val randomnessCentipawns: Int
) {
    BEGINNER("BEGINNER", "Beginner", 600, 1, 220),
    EASY("EASY", "Easy", 950, 2, 95),
    INTERMEDIATE("INTERMEDIATE", "Intermediate", 1300, 2, 18),
    HARD("HARD", "Hard", 1650, 3, 0),
    EXPERT("EXPERT", "Expert", 2000, 4, 0);

    companion object {
        fun fromKey(key: String): DifficultyLevel =
            entries.firstOrNull { it.key == key } ?: INTERMEDIATE
    }
}

enum class GameMode(val key: String, val displayName: String) {
    COMPUTER("COMPUTER", "Computer"),
    OFFLINE_2P("OFFLINE_2P", "Offline 2P"),
    ONLINE("ONLINE", "Online");

    companion object {
        fun fromKey(key: String): GameMode =
            entries.firstOrNull { it.key == key } ?: COMPUTER
    }
}

enum class ColorChoice(val label: String) {
    WHITE("White"),
    BLACK("Black"),
    RANDOM("Random")
}
