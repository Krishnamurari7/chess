package com.example.chess.content

import java.util.Calendar

enum class PuzzleCategory(val displayName: String, val hindiName: String) {
    MATE_IN_ONE("Mate in 1", "1 चाल में शहमात"),
    MATE_IN_TWO("Mate in 2", "2 चाल में शहमात"),
    FORK("Fork", "फ़ोर्क (दोहरा हमला)"),
    PIN("Pin", "पिन"),
    SKEWER("Skewer", "स्क्यूअर"),
    DISCOVERED_ATTACK("Discovered Attack", "डिस्कवर्ड अटैक"),
    TACTICAL_CAPTURE("Tactical Capture", "रणनीतिक कब्ज़ा")
}

data class ChessPuzzle(
    val id: String,
    val title: String,
    val category: PuzzleCategory,
    val difficultyRating: Int,
    val fen: String,
    /** Sequence of UCI moves: index 0 = player move 1, index 1 = opponent reply, index 2 = player move 2, etc. */
    val solutionUci: List<String>,
    val hintText: String,
    val explanation: String
)

object PuzzleRepository {

    val allPuzzles: List<ChessPuzzle> = listOf(
        // ==================== MATE IN ONE (6) ====================
        ChessPuzzle(
            id = "puz_01",
            title = "Back-Rank Rook Mate",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 800,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hintText = "Black's king is trapped behind its own pawns on the 8th rank.",
            explanation = "Rd8# delivers a classic back-rank checkmate."
        ),
        ChessPuzzle(
            id = "puz_02",
            title = "Scholar's Finale",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 820,
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hintText = "Attack the weak f7 pawn supported by the bishop on c4.",
            explanation = "Qxf7# is checkmate because the c4 bishop protects the queen."
        ),
        ChessPuzzle(
            id = "puz_03",
            title = "Smothered Knight Finish",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 950,
            fen = "6rk/6pp/7N/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h6f7"),
            hintText = "The Black king is completely boxed in by its own rook and pawns.",
            explanation = "Nf7# delivers a classic smothered mate."
        ),
        ChessPuzzle(
            id = "puz_04",
            title = "Arabian Corner Mate",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 980,
            fen = "7k/2R5/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("c7h7"),
            hintText = "Coordinate your rook and knight against the cornered king.",
            explanation = "Rh7# is supported by the knight on f6, which also seals g8."
        ),
        ChessPuzzle(
            id = "puz_05",
            title = "Knight-Guarded Back Rank",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 920,
            fen = "5r1k/4N1pp/8/8/8/8/6PP/5R1K w - - 0 1",
            solutionUci = listOf("f1f8"),
            hintText = "Your knight on e7 already controls the g8 escape square.",
            explanation = "Rxf8# captures the defender and delivers checkmate."
        ),
        ChessPuzzle(
            id = "puz_06",
            title = "Long Diagonal Battery",
            category = PuzzleCategory.MATE_IN_ONE,
            difficultyRating = 880,
            fen = "5rk1/5p1p/6p1/8/3Q4/8/1B3PPP/6K1 w - - 0 1",
            solutionUci = listOf("d4g7"),
            hintText = "The bishop on b2 aims directly at g7 next to the Black king.",
            explanation = "Qg7# finishes the game on the weakened dark squares."
        ),

        // ==================== MATE IN TWO (5) ====================
        ChessPuzzle(
            id = "puz_07",
            title = "Doubled Rooks Invasion",
            category = PuzzleCategory.MATE_IN_TWO,
            difficultyRating = 1050,
            fen = "r5k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "a8e8", "e1e8"),
            hintText = "Force the enemy rook to abandon the back rank with a check.",
            explanation = "1. Re8+ Rxe8 2. Rxe8# wins by overloading the defender."
        ),
        ChessPuzzle(
            id = "puz_08",
            title = "Philidor's Smothered Legacy",
            category = PuzzleCategory.MATE_IN_TWO,
            difficultyRating = 1350,
            fen = "r6k/6pp/7N/8/8/1Q6/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("b3g8", "a8g8", "h6f7"),
            hintText = "Sacrifice your Queen on g8 so the rook seals the king's tomb.",
            explanation = "1. Qg8+ Rxg8 2. Nf7# is the iconic smothered checkmate!"
        ),
        ChessPuzzle(
            id = "puz_09",
            title = "Queen Decoy on e8",
            category = PuzzleCategory.MATE_IN_TWO,
            difficultyRating = 1120,
            fen = "r3r1k1/5ppp/8/8/8/8/4QPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "a8e8", "e1e8"),
            hintText = "Trade your queen into e8 to clear the file for your rook.",
            explanation = "1. Qxe8+ Rxe8 2. Rxe8# delivers checkmate on the back rank."
        ),
        ChessPuzzle(
            id = "puz_10",
            title = "Anastasia's Queen Sacrifice",
            category = PuzzleCategory.MATE_IN_TWO,
            difficultyRating = 1400,
            fen = "r6k/4N1pp/8/8/8/3QR3/5PP1/6K1 w - - 0 1",
            solutionUci = listOf("d3h7", "h8h7", "e3h3"),
            hintText = "Draw the king onto the h-file with a dramatic queen sacrifice.",
            explanation = "1. Qxh7+ Kxh7 2. Rh3# works because Ne7 guards g8 and g6."
        ),
        ChessPuzzle(
            id = "puz_11",
            title = "Deflection on d8",
            category = PuzzleCategory.MATE_IN_TWO,
            difficultyRating = 1150,
            fen = "r5k1/1p3ppp/8/3Q4/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d5d8", "a8d8", "d1d8"),
            hintText = "Check on d8 to lure the a8 rook away.",
            explanation = "1. Qd8+ Rxd8 2. Rxd8# forces back-rank checkmate."
        ),

        // ==================== FORK (5) ====================
        ChessPuzzle(
            id = "puz_12",
            title = "Royal Knight Fork",
            category = PuzzleCategory.FORK,
            difficultyRating = 950,
            fen = "4k3/8/4q3/3N4/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d5c7"),
            hintText = "Jump your knight to a square that checks the king and attacks the queen.",
            explanation = "Nc7+ forks the Black king on e8 and the queen on e6!"
        ),
        ChessPuzzle(
            id = "puz_13",
            title = "Family Knight Fork",
            category = PuzzleCategory.FORK,
            difficultyRating = 1020,
            fen = "r3k3/8/8/1N6/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("b5c7"),
            hintText = "Find the square where your knight checks the king and hits the rook.",
            explanation = "Nc7+ forks the Black king on e8 and rook on a8."
        ),
        ChessPuzzle(
            id = "puz_14",
            title = "Kingside Royal Fork",
            category = PuzzleCategory.FORK,
            difficultyRating = 1080,
            fen = "6k1/3q1p1p/8/8/6N1/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("g4f6"),
            hintText = "Exploit the open g-file to fork the king and queen with your knight.",
            explanation = "Nf6+ forks the Black king on g8 and queen on d7!"
        ),
        ChessPuzzle(
            id = "puz_15",
            title = "Queen Double Attack",
            category = PuzzleCategory.FORK,
            difficultyRating = 1000,
            fen = "4k2r/5ppp/8/8/3Q4/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d4e5"),
            hintText = "Check the king on the e-file while targeting the corner rook diagonally.",
            explanation = "Qe5+ forks the king on e8 and the undefended rook on h8."
        ),
        ChessPuzzle(
            id = "puz_16",
            title = "Pawn Center Fork",
            category = PuzzleCategory.FORK,
            difficultyRating = 900,
            fen = "4k3/8/2n1b3/8/3P4/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d4d5"),
            hintText = "Advance your center pawn to attack both minor pieces at once.",
            explanation = "d5 forks the knight on c6 and bishop on e6."
        ),

        // ==================== PIN (4) ====================
        ChessPuzzle(
            id = "puz_17",
            title = "Absolute Rook Pin",
            category = PuzzleCategory.PIN,
            difficultyRating = 1050,
            fen = "4k3/4q3/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1e1"),
            hintText = "Pin the Black queen directly to the king on the e-file.",
            explanation = "Re1 pins the queen to the king so the queen cannot escape."
        ),
        ChessPuzzle(
            id = "puz_18",
            title = "Bishop Diagonal Pin",
            category = PuzzleCategory.PIN,
            difficultyRating = 1080,
            fen = "6k1/5p1p/4r1p1/8/8/1B6/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("b3e6"),
            hintText = "Capture the pinned rook using the active bishop diagonal.",
            explanation = "Bxe6 wins the rook cleanly because the f7 pawn is pinned to g8."
        ),
        ChessPuzzle(
            id = "puz_19",
            title = "Exploiting the File Pin",
            category = PuzzleCategory.PIN,
            difficultyRating = 1150,
            fen = "4k3/4r3/8/5P2/8/8/5P1P/4R1K1 w - - 0 1",
            solutionUci = listOf("e1e7"),
            hintText = "Trade into the pinned rook to simplify into a winning endgame.",
            explanation = "Rxe7+ forces the king to retake while White keeps a decisive passed pawn."
        ),
        ChessPuzzle(
            id = "puz_20",
            title = "Pinning the Queen to the King",
            category = PuzzleCategory.PIN,
            difficultyRating = 1100,
            fen = "6k1/7p/4q3/8/8/8/5PPP/3B2K1 w - - 0 1",
            solutionUci = listOf("d1b3"),
            hintText = "Align your light-squared bishop on the a2-g8 diagonal.",
            explanation = "Bb3 pins the Black queen on e6 directly to the king on g8!"
        ),

        // ==================== SKEWER (4) ====================
        ChessPuzzle(
            id = "puz_21",
            title = "Rook File Skewer",
            category = PuzzleCategory.SKEWER,
            difficultyRating = 1020,
            fen = "4q3/8/8/8/8/4k3/8/3R2K1 w - - 0 1",
            solutionUci = listOf("d1e1"),
            hintText = "Check the king on the e-file so it must step aside and expose the queen.",
            explanation = "Re1+ skewers the king on e3 and the queen behind it on e8!"
        ),
        ChessPuzzle(
            id = "puz_22",
            title = "Rank Skewer for the Rook",
            category = PuzzleCategory.SKEWER,
            difficultyRating = 1060,
            fen = "r3k3/8/8/8/8/8/5P1P/6RK w - - 0 1",
            solutionUci = listOf("g1g8"),
            hintText = "Check the king along the 8th rank to win the rook on a8.",
            explanation = "Rg8+ forces the king off the back rank and wins the a8 rook."
        ),
        ChessPuzzle(
            id = "puz_23",
            title = "Bishop Royal Skewer",
            category = PuzzleCategory.SKEWER,
            difficultyRating = 1120,
            fen = "7q/8/5k2/8/8/8/3B1PPP/6K1 w - - 0 1",
            solutionUci = listOf("d2c3"),
            hintText = "Attack the king along the a1-h8 diagonal with the queen behind it.",
            explanation = "Bc3+ skewers the king on f6 and the queen on h8!"
        ),
        ChessPuzzle(
            id = "puz_24",
            title = "Queen Diagonal Skewer",
            category = PuzzleCategory.SKEWER,
            difficultyRating = 1100,
            fen = "6r1/8/4k3/8/8/8/1Q3PPP/6K1 w - - 0 1",
            solutionUci = listOf("b2b3"),
            hintText = "Check the king along the a2-g8 diagonal to win the rook on g8.",
            explanation = "Qb3+ forces the king aside so White captures the rook on g8."
        ),

        // ==================== DISCOVERED ATTACK (4) ====================
        ChessPuzzle(
            id = "puz_25",
            title = "Discovered Check Wins Queen",
            category = PuzzleCategory.DISCOVERED_ATTACK,
            difficultyRating = 1180,
            fen = "4k3/8/1q6/4B3/8/8/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e5d4"),
            hintText = "Move your bishop to attack the queen while uncovering check from the rook.",
            explanation = "Bd4+ discovers check from the e1 rook and wins the Black queen on b6!"
        ),
        ChessPuzzle(
            id = "puz_26",
            title = "Unleashing the e-File Rook",
            category = PuzzleCategory.DISCOVERED_ATTACK,
            difficultyRating = 1200,
            fen = "4k3/8/2q5/4N3/8/8/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e5c6"),
            hintText = "Capture the queen directly with your knight while revealing rook check!",
            explanation = "Nxc6+ wins the Black queen with a devastating discovered check."
        ),
        ChessPuzzle(
            id = "puz_27",
            title = "Bishop Uncovers Queen Attack",
            category = PuzzleCategory.DISCOVERED_ATTACK,
            difficultyRating = 1220,
            fen = "4k2r/8/8/4B3/8/8/4QPPP/6K1 w - - 0 1",
            solutionUci = listOf("e5f6"),
            hintText = "Step your bishop off the e-file to uncover queen check and target the h8 rook.",
            explanation = "Bf6+ reveals check from the e2 queen while attacking the corner rook on h8!"
        ),
        ChessPuzzle(
            id = "puz_28",
            title = "Double Attack Discovery",
            category = PuzzleCategory.DISCOVERED_ATTACK,
            difficultyRating = 1250,
            fen = "4k3/8/7r/4B3/8/8/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e5f4"),
            hintText = "Step the bishop off the e-file to uncover check while hitting the h6 rook.",
            explanation = "Bf4+ discovers check from the e1 rook and attacks the rook on h6!"
        ),

        // ==================== TACTICAL CAPTURE (4) ====================
        ChessPuzzle(
            id = "puz_29",
            title = "Winning the Queen Trade",
            category = PuzzleCategory.TACTICAL_CAPTURE,
            difficultyRating = 1150,
            fen = "3r2k1/5ppp/3q4/8/8/8/3Q1PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d2d6", "d8d6", "d1d6"),
            hintText = "Your queen and rook both attack d6—start the capture sequence!",
            explanation = "1. Qxd6 Rxd6 2. Rxd6 leaves White a full rook ahead!"
        ),
        ChessPuzzle(
            id = "puz_30",
            title = "Capturing the Hanging Queen",
            category = PuzzleCategory.TACTICAL_CAPTURE,
            difficultyRating = 900,
            fen = "r3k2r/ppp2ppp/2n5/3q4/8/2N5/PPP2PPP/R1B1K2R w KQkq - 0 1",
            solutionUci = listOf("c3d5"),
            hintText = "Black's queen in the center is completely undefended.",
            explanation = "Nxd5 wins Black's queen immediately."
        ),
        ChessPuzzle(
            id = "puz_31",
            title = "Promoting to Victory",
            category = PuzzleCategory.TACTICAL_CAPTURE,
            difficultyRating = 960,
            fen = "3r3k/4P1pp/8/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("e7d8q"),
            hintText = "Capture the rook on d8 and promote your pawn to a Queen!",
            explanation = "exd8=Q# wins the rook and delivers immediate back-rank checkmate!"
        ),
        ChessPuzzle(
            id = "puz_32",
            title = "En Passant Tactical Breakthrough",
            category = PuzzleCategory.TACTICAL_CAPTURE,
            difficultyRating = 1100,
            fen = "4k3/8/8/3pP3/8/8/5PPP/4K3 w - d6 0 1",
            solutionUci = listOf("e5d6"),
            hintText = "Black's d-pawn just jumped two squares. Use En Passant to create a passed pawn!",
            explanation = "exd6 captures en passant and creates an unstoppable passed d-pawn."
        )
    )

    fun getDailyPuzzle(): ChessPuzzle {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return allPuzzles[day % allPuzzles.size]
    }
}
