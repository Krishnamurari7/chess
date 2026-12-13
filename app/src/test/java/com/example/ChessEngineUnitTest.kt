package com.example

import com.example.chess.content.LessonRepository
import com.example.chess.content.PuzzleCategory
import com.example.chess.content.PuzzleRepository
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ComputerAiEngine
import com.example.chess.engine.DifficultyLevel
import com.example.chess.engine.GameStatus
import com.example.chess.engine.INITIAL_FEN
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.data.remote.ChessFirestoreRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineUnitTest {

    @Test
    fun initialPositionHas20LegalMovesAndRoundTripsFen() {
        val pos = ChessEngine.initialPosition()
        assertEquals(INITIAL_FEN, pos.toFen())
        assertEquals(20, ChessEngine.generateLegalMoves(pos).size)
        assertEquals(GameStatus.IN_PROGRESS, ChessEngine.evaluateGameStatus(pos))
    }

    @Test
    fun illegalMovesAndPinnedPiecesAreRejected() {
        val pos = ChessEngine.initialPosition()
        // White pawn cannot jump 3 squares or move backwards
        assertNull(ChessEngine.makeMoveUci(pos, "e2e5"))
        assertNull(ChessEngine.makeMoveUci(pos, "e7e5")) // Wrong side to move

        // Pinned rook on e2 cannot leave e-file with black rook on e8 and white king on e1
        val pinnedFen = "4r1k1/8/8/8/8/8/4R3/4K3 w - - 0 1"
        val pinnedPos = ChessEngine.parseFen(pinnedFen)!!
        assertNull(ChessEngine.makeMoveUci(pinnedPos, "e2d2"))
        assertNotNull(ChessEngine.makeMoveUci(pinnedPos, "e2e5"))
    }

    @Test
    fun castlingKingsideQueensideAndRestrictionsWork() {
        // Both sides castling legal
        val fen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"
        val pos = ChessEngine.parseFen(fen)!!
        val ks = ChessEngine.makeMoveUci(pos, "e1g1")
        assertNotNull(ks)
        assertEquals("O-O", ks!!.second.san)
        assertEquals(PieceType.ROOK, ks.first.pieceAt(Square.fromAlgebraic("f1")!!)?.type)

        val qs = ChessEngine.makeMoveUci(pos, "e1c1")
        assertNotNull(qs)
        assertEquals("O-O-O", qs!!.second.san)
        assertEquals(PieceType.ROOK, qs.first.pieceAt(Square.fromAlgebraic("d1")!!)?.type)

        // Cannot castle through attacked square f1 (Black rook on f8)
        val blockedFen = "r3kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1"
        val blockedPos = ChessEngine.parseFen(blockedFen)!!
        assertNull(ChessEngine.makeMoveUci(blockedPos, "e1g1"))
        assertNotNull(ChessEngine.makeMoveUci(blockedPos, "e1c1"))
    }

    @Test
    fun enPassantCaptureWorksProperly() {
        var pos = ChessEngine.initialPosition()
        for (uci in listOf("e2e4", "a7a6", "e4e5", "d7d5")) {
            pos = ChessEngine.makeMoveUci(pos, uci)!!.first
        }
        assertEquals(Square.fromAlgebraic("d6"), pos.enPassantTarget)
        val ep = ChessEngine.makeMoveUci(pos, "e5d6")
        assertNotNull(ep)
        assertTrue(ep!!.second.move.isEnPassant)
        assertNull(ep.first.pieceAt(Square.fromAlgebraic("d5")!!))
        assertEquals(PieceType.PAWN, ep.first.pieceAt(Square.fromAlgebraic("d6")!!)?.type)
    }

    @Test
    fun pawnPromotionSupportsAllFourPieces() {
        val fen = "8/4P1k1/8/8/8/8/8/6K1 w - - 0 1"
        val pos = ChessEngine.parseFen(fen)!!
        assertTrue(ChessEngine.isPromotionRequired(pos, Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e8")!!))
        for ((suffix, expectedType) in listOf("q" to PieceType.QUEEN, "r" to PieceType.ROOK, "b" to PieceType.BISHOP, "n" to PieceType.KNIGHT)) {
            val res = ChessEngine.makeMoveUci(pos, "e7e8$suffix")
            assertNotNull("Promotion to $suffix must be legal", res)
            assertEquals(expectedType, res!!.first.pieceAt(Square.fromAlgebraic("e8")!!)?.type)
        }
    }

    @Test
    fun checkmateStalemateInsufficientMaterialAnd50MoveDrawDetected() {
        // Fool's mate
        var pos = ChessEngine.initialPosition()
        for (uci in listOf("f2f3", "e7e5", "g2g4", "d8h4")) {
            pos = ChessEngine.makeMoveUci(pos, uci)!!.first
        }
        assertEquals(GameStatus.CHECKMATE_BLACK_WINS, ChessEngine.evaluateGameStatus(pos))

        // Classic stalemate (Black king on h8, White queen g6, White king f7)
        val stalematePos = ChessEngine.parseFen("7k/5K2/6Q1/8/8/8/8/8 b - - 0 1")!!
        assertEquals(GameStatus.STALEMATE, ChessEngine.evaluateGameStatus(stalematePos))

        // Insufficient material (K+N vs K)
        val insuffPos = ChessEngine.parseFen("8/8/8/4k3/8/8/3N4/4K3 w - - 0 1")!!
        assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL, ChessEngine.evaluateGameStatus(insuffPos))

        // Fifty-move rule (White rook on a2 so Black king on e5 is not illegally in check on White's turn)
        val fiftyPos = ChessEngine.parseFen("8/8/8/4k3/8/8/R7/4K3 w - - 100 60")!!
        assertEquals(GameStatus.DRAW_FIFTY_MOVE_RULE, ChessEngine.evaluateGameStatus(fiftyPos))
    }

    @Test
    fun threefoldRepetitionIsDetected() {
        var pos = ChessEngine.initialPosition()
        val history = mutableListOf(pos.repetitionKey())
        val cycle = listOf("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")
        for (uci in cycle) {
            pos = ChessEngine.makeMoveUci(pos, uci)!!.first
            history.add(pos.repetitionKey())
        }
        assertEquals(GameStatus.DRAW_THREEFOLD_REPETITION, ChessEngine.evaluateGameStatus(pos, history))
    }

    @Test
    fun pgnExportAndImportRoundTripMatchesMoves() {
        var pos = ChessEngine.initialPosition()
        val records = mutableListOf<com.example.chess.engine.MoveRecord>()
        for (uci in listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6", "b5a4")) {
            val (next, rec) = ChessEngine.makeMoveUci(pos, uci)!!
            pos = next
            records.add(rec)
        }
        val pgn = ChessEngine.buildPgn(records, "Alice", "Bob", GameStatus.IN_PROGRESS)
        val imported = ChessEngine.importPgn(pgn)
        assertNotNull(imported)
        assertEquals(records.map { it.uci }, imported!!.second.map { it.uci })
        assertEquals(pos.toFen(), imported.first.toFen())
    }

    @Test
    fun computerAiEngineFindsForcedMateInOne() = runBlocking {
        val pos = ChessEngine.parseFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")!!
        val best = ComputerAiEngine.findBestMove(pos, DifficultyLevel.HARD, timeLimitMs = 1500L)
        assertNotNull(best)
        assertEquals("d1d8", best!!.toUci())
    }

    @Test
    fun eloCalculationBehavesAsExpected() {
        assertEquals(1216L, ChessFirestoreRepository.calculateNewElo(1200L, 1200L, 1.0))
        assertEquals(1184L, ChessFirestoreRepository.calculateNewElo(1200L, 1200L, 0.0))
        assertEquals(1200L, ChessFirestoreRepository.calculateNewElo(1200L, 1200L, 0.5))
    }

    @Test
    fun all32PuzzlesHaveValidFensAndLegalSolutionSequences() {
        assertTrue("Expected at least 30 puzzles", PuzzleRepository.allPuzzles.size >= 30)
        assertEquals(PuzzleCategory.entries.size, PuzzleRepository.allPuzzles.map { it.category }.toSet().size)

        for (puzzle in PuzzleRepository.allPuzzles) {
            var pos = ChessEngine.parseFen(puzzle.fen)
            assertNotNull("Invalid FEN in puzzle ${puzzle.id}: ${puzzle.fen}", pos)
            assertTrue("Empty solution in puzzle ${puzzle.id}", puzzle.solutionUci.isNotEmpty())

            for ((idx, uci) in puzzle.solutionUci.withIndex()) {
                val res = ChessEngine.makeMoveUci(pos!!, uci)
                assertNotNull("Illegal move #$idx ($uci) in puzzle ${puzzle.id} (${puzzle.title}) from FEN ${pos.toFen()}", res)
                pos = res!!.first
            }

            if (puzzle.category == PuzzleCategory.MATE_IN_ONE || puzzle.category == PuzzleCategory.MATE_IN_TWO) {
                val status = ChessEngine.evaluateGameStatus(pos!!)
                val isMate = status == GameStatus.CHECKMATE_WHITE_WINS || status == GameStatus.CHECKMATE_BLACK_WINS
                assertTrue(
                    "Puzzle ${puzzle.id} (${puzzle.title}) expected checkmate at end of solution, got $status (FEN: ${pos.toFen()})",
                    isMate
                )
            }
        }
    }

    @Test
    fun all9LessonsHaveValidFensAndLegalPracticeMoves() {
        assertEquals(9, LessonRepository.allLessons.size)
        for (lesson in LessonRepository.allLessons) {
            val pos = ChessEngine.parseFen(lesson.fen)
            assertNotNull("Invalid FEN in lesson ${lesson.id}", pos)
            assertTrue("Lesson ${lesson.id} must have acceptedMovesUci", lesson.acceptedMovesUci.isNotEmpty())
            assertFalse("Lesson ${lesson.id} missing Hindi title", lesson.titleHi.isBlank())
            for (uci in lesson.acceptedMovesUci) {
                val res = ChessEngine.makeMoveUci(pos!!, uci)
                assertNotNull("Illegal lesson practice move $uci in ${lesson.id}", res)
            }
        }
    }

    @Test
    fun parseFenRejectsInvalidBoardStates() {
        // Missing White king
        assertNull(ChessEngine.parseFen("4k3/8/8/8/8/8/8/8 w - - 0 1"))
        // Duplicate White king
        assertNull(ChessEngine.parseFen("4k3/8/8/8/8/8/4K3/4K3 w - - 0 1"))
        // Pawn on rank 8 or rank 1
        assertNull(ChessEngine.parseFen("4k2P/8/8/8/8/8/8/4K3 w - - 0 1"))
        assertNull(ChessEngine.parseFen("4k3/8/8/8/8/8/8/p3K3 w - - 0 1"))
        // Invalid en-passant square
        assertNull(ChessEngine.parseFen("4k3/8/8/8/8/8/8/4K3 w - z9 0 1"))
        // Side NOT to move already in check (White to move, Black king in check by White rook)
        assertNull(ChessEngine.parseFen("4k3/4R3/8/8/8/8/8/4K3 w - - 0 1"))
    }

    @Test
    fun extractStartFenFromPgnParsesCustomAndStandardHeaders() {
        val customFen = "4k3/8/8/8/8/8/4Q3/4K3 w - - 0 1"
        val customPgn = """
            [Event "Custom"]
            [SetUp "1"]
            [FEN "$customFen"]

            1. Qe6+ Kf8
        """.trimIndent()
        assertEquals(customFen, ChessEngine.extractStartFenFromPgn(customPgn))
        assertEquals(INITIAL_FEN, ChessEngine.extractStartFenFromPgn("1. e4 e5 2. Nf3 Nc6"))
    }

    @Test
    fun offlineComputerEngineReturnsLegalMovesAcrossAllFiveLevels() = runBlocking {
        val midgame = ChessEngine.parseFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")!!
        val legalMoves = ChessEngine.generateLegalMoves(midgame).map { it.toUci() }.toSet()
        for (level in DifficultyLevel.entries) {
            val chosen = ComputerAiEngine.findBestMove(midgame, level, timeLimitMs = 250L)
            assertNotNull("AI level $level must return a move", chosen)
            assertTrue(
                "AI level $level returned illegal move ${chosen!!.toUci()}",
                chosen.toUci() in legalMoves
            )
            assertNotNull(
                "Applying AI move for $level must succeed",
                ChessEngine.makeMoveUci(midgame, chosen.toUci())
            )
        }
    }
}

