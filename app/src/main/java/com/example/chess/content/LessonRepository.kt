package com.example.chess.content

data class ChessLesson(
    val id: String,
    val number: Int,
    val titleEn: String,
    val titleHi: String,
    val summaryEn: String,
    val summaryHi: String,
    val explanationEn: String,
    val explanationHi: String,
    val practicePromptEn: String,
    val practicePromptHi: String,
    val fen: String,
    /** One or more accepted UCI moves that complete the interactive lesson drill. */
    val acceptedMovesUci: List<String>
)

data class AchievementDef(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val descEn: String,
    val descHi: String,
    val iconKey: String
)

object LessonRepository {

    val allLessons: List<ChessLesson> = listOf(
        ChessLesson(
            id = "lesson_01_board",
            number = 1,
            titleEn = "Chessboard Introduction",
            titleHi = "शतरंज बोर्ड का परिचय",
            summaryEn = "Files a-h, ranks 1-8, and the golden center squares.",
            summaryHi = "फ़ाइलें a-h, रैंक 1-8 और केंद्र के चार महत्वपूर्ण वर्ग।",
            explanationEn = "A chessboard has 64 alternating light and dark squares arranged in 8 files (a through h) and 8 ranks (1 through 8). Always place a light square on your bottom-right corner. The four center squares (d4, e4, d5, e5) are the most valuable territory on the board.",
            explanationHi = "शतरंज बोर्ड में 64 हल्के और गहरे वर्ग होते हैं जो 8 फ़ाइलों (a से h) और 8 रैंकों (1 से 8) में बंटे होते हैं। हमेशा अपने दाएँ कोने में हल्का वर्ग रखें। बीच के चार वर्ग (d4, e4, d5, e5) बोर्ड का सबसे कीमती क्षेत्र होते हैं।",
            practicePromptEn = "Claim the center! Advance your e2 pawn two squares to e4.",
            practicePromptHi = "केंद्र पर कब्ज़ा करें! अपने e2 प्यादे को दो घर आगे e4 पर चलें।",
            fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            acceptedMovesUci = listOf("e2e4", "d2d4")
        ),
        ChessLesson(
            id = "lesson_02_pieces",
            number = 2,
            titleEn = "Chess Piece Movement",
            titleHi = "मोहरों की चाल",
            summaryEn = "How Rooks, Bishops, Knights, Queens, Kings, and Pawns move.",
            summaryHi = "हाथी, ऊँट, घोड़ा, वज़ीर, राजा और प्यादे कैसे चलते हैं।",
            explanationEn = "Rooks slide straight along files and ranks. Bishops glide diagonally. Queens combine both Rook and Bishop movement. Knights leap in an L-shape (2 squares + 1 square perpendicular) and are the only piece that can jump over others.",
            explanationHi = "हाथी सीधी रेखाओं में चलता है। ऊँट तिरछा चलता है। वज़ीर हाथी और ऊँट दोनों की तरह चलता है। घोड़ा L-आकार (2 घर + 1 घर) में कूदता है और अकेला ऐसा मोहरा है जो दूसरे मोहरों के ऊपर से छलांग लगा सकता है।",
            practicePromptEn = "Develop your Knight! Jump the g1 Knight to f3 to control the center.",
            practicePromptHi = "अपने घोड़े को सक्रिय करें! g1 के घोड़े को f3 पर ले जाएं।",
            fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 1",
            acceptedMovesUci = listOf("g1f3", "b1c3")
        ),
        ChessLesson(
            id = "lesson_03_checkmate",
            number = 3,
            titleEn = "Check and Checkmate",
            titleHi = "शह और शहमात",
            summaryEn = "Attacking the King and ending the game with checkmate.",
            summaryHi = "राजा पर हमला करना और शहमात से खेल जीतना।",
            explanationEn = "When a King is under attack, it is in Check and must escape immediately by moving, blocking, or capturing the attacker. If no legal move removes the check, it is Checkmate and the game ends immediately.",
            explanationHi = "जब राजा पर हमला होता है, तो उसे 'शह' (Check) कहते हैं और राजा को तुरंत बचाना ज़रूरी है—राजा को हटाकर, रास्ता रोककर या हमलावर को मारकर। यदि बचने की कोई वैध चाल न हो, तो वह 'शहमात' (Checkmate) होती है और खेल समाप्त हो जाता है।",
            practicePromptEn = "Deliver Checkmate! Move your Rook to d8 to trap the Black King.",
            practicePromptHi = "शहमात दें! अपने हाथी को d8 पर ले जाकर काले राजा को घेरें।",
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            acceptedMovesUci = listOf("d1d8")
        ),
        ChessLesson(
            id = "lesson_04_castling",
            number = 4,
            titleEn = "Castling",
            titleHi = "कैसलिंग (किलेबंदी)",
            summaryEn = "Protect your King and activate your Rook in one special move.",
            summaryHi = "एक विशेष चाल में राजा को सुरक्षित करें और हाथी को सक्रिय करें।",
            explanationEn = "Castling moves the King two squares toward a Rook, while the Rook hops over to the adjacent square. Neither piece may have moved before, squares between must be empty, and the King cannot castle out of, through, or into check.",
            explanationHi = "कैसलिंग में राजा हाथी की ओर दो घर चलता है और हाथी उसके बगल वाले घर पर कूद जाता है। इसके लिए राजा और हाथी पहले न चले हों, बीच के घर खाली हों, और राजा शह में न हो।",
            practicePromptEn = "Castle Kingside! Move your King from e1 to g1.",
            practicePromptHi = "राजा की ओर कैसलिंग करें! अपने राजा को e1 से g1 पर चलें।",
            fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
            acceptedMovesUci = listOf("e1g1")
        ),
        ChessLesson(
            id = "lesson_05_en_passant",
            number = 5,
            titleEn = "En Passant",
            titleHi = "एन पासां (विशेष प्यादा कब्ज़ा)",
            summaryEn = "Capturing a pawn that just jumped two squares past yours.",
            summaryHi = "दो घर कूदकर बगल में आए विरोधी प्यादे को मारना।",
            explanationEn = "If an enemy pawn advances two squares from its starting rank and lands right beside your pawn on the 5th rank (4th for Black), you may capture it diagonally on the very next turn as if it had moved only one square.",
            explanationHi = "जब विरोधी का प्यादा शुरुआती स्थान से दो घर आगे बढ़कर आपके प्यादे के ठीक बगल में आ जाए, तो आप अगली ही चाल में उसे तिरछा मार सकते हैं, जैसे वह केवल एक ही घर चला हो।",
            practicePromptEn = "Black just played d7-d5! Capture En Passant by moving e5 to d6.",
            practicePromptHi = "काले ने अभी d7-d5 चला! e5 प्यादे को d6 पर चलकर एन पासां कब्ज़ा करें।",
            fen = "rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3",
            acceptedMovesUci = listOf("e5d6")
        ),
        ChessLesson(
            id = "lesson_06_promotion",
            number = 6,
            titleEn = "Pawn Promotion",
            titleHi = "प्यादे की पदोन्नति (प्रमोशन)",
            summaryEn = "Transform a pawn reaching the far rank into a Queen, Rook, Bishop, or Knight.",
            summaryHi = "अंतिम पंक्ति पर पहुँचने पर प्यादे को वज़ीर, हाथी, ऊँट या घोड़े में बदलें।",
            explanationEn = "When your pawn reaches the opposite end of the board (rank 8 for White, rank 1 for Black), it immediately promotes into a Queen, Rook, Bishop, or Knight of your choice—most commonly a powerful Queen!",
            explanationHi = "जब आपका प्यादा बोर्ड के दूसरे छोर (सफ़ेद के लिए 8वीं रैंक, काले के लिए पहली रैंक) पर पहुँचता है, तो वह तुरंत वज़ीर, हाथी, ऊँट या घोड़े में बदल जाता है।",
            practicePromptEn = "Promote your pawn! Push e7 to e8 and promote to a Queen.",
            practicePromptHi = "अपने प्यादे का प्रमोशन करें! e7 प्यादे को e8 पर ले जाएं।",
            fen = "8/4P2k/8/8/8/8/6K1/8 w - - 0 1",
            acceptedMovesUci = listOf("e7e8q", "e7e8r")
        ),
        ChessLesson(
            id = "lesson_07_opening",
            number = 7,
            titleEn = "Opening Principles",
            titleHi = "ओपनिंग के सुनहरे नियम",
            summaryEn = "Control the center, develop Knights & Bishops, and castle early.",
            summaryHi = "केंद्र पर नियंत्रण, मोहरों का विकास और जल्दी कैसलिंग।",
            explanationEn = "Follow three golden rules in the opening: 1) Fight for the center with pawns and pieces, 2) Develop your Knights and Bishops before moving the same piece twice, and 3) Castle your King to safety quickly.",
            explanationHi = "ओपनिंग के तीन सुनहरे नियम: 1) प्यादों और मोहरों से केंद्र पर नियंत्रण करें, 2) एक ही मोहरे को बार-बार चलने के बजाय घोड़े और ऊँट बाहर निकालें, और 3) जल्दी कैसलिंग करके राजा को सुरक्षित करें।",
            practicePromptEn = "Develop your Bishop actively! Place the f1 Bishop on c4 aiming at f7.",
            practicePromptHi = "अपने ऊँट को सक्रिय करें! f1 के ऊँट को c4 पर चलें।",
            fen = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
            acceptedMovesUci = listOf("f1c4", "f1b5")
        ),
        ChessLesson(
            id = "lesson_08_tactics",
            number = 8,
            titleEn = "Basic Tactics: Forks & Pins",
            titleHi = "बुनियादी रणनीति: फ़ोर्क और पिन",
            summaryEn = "Attack two valuable pieces at once to win material.",
            summaryHi = "एक साथ दो कीमती मोहरों पर हमला करके बढ़त बनाएं।",
            explanationEn = "A Fork attacks two or more enemy pieces simultaneously (Knights are famous for royal forks against King and Queen). A Pin traps a piece because moving it would expose a more valuable piece behind it.",
            explanationHi = "फ़ोर्क में एक ही मोहरा एक साथ दो या अधिक विरोधी मोहरों पर हमला करता है। पिन में कोई मोहरा इसलिए नहीं हिल सकता क्योंकि उसके पीछे राजा या वज़ीर जैसा बड़ा मोहरा होता है।",
            practicePromptEn = "Execute a Royal Fork! Jump your Knight to c7 to attack King and Rook.",
            practicePromptHi = "रॉयल फ़ोर्क करें! अपने घोड़े को c7 पर ले जाकर राजा और हाथी दोनों पर हमला करें।",
            fen = "r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1",
            acceptedMovesUci = listOf("b5c7")
        ),
        ChessLesson(
            id = "lesson_09_mistakes",
            number = 9,
            titleEn = "Avoiding Beginner Mistakes",
            titleHi = "शुरुआती गलतियों से बचें",
            summaryEn = "Spot hanging pieces and stop early checkmate threats like Scholar's Mate.",
            summaryHi = "असुरक्षित मोहरों को बचाएं और शुरुआती शहमात के खतरों को रोकें।",
            explanationEn = "Before every move, ask: 'What is my opponent threatening?' Always protect undefended pieces, avoid bringing your Queen out too early into traps, and watch for mate threats on f7/f2.",
            explanationHi = "हर चाल से पहले सोचें: 'मेरा विरोधी क्या खतरा बना रहा है?' हमेशा बिना सुरक्षा वाले मोहरों की रक्षा करें, वज़ीर को बहुत जल्दी बाहर न निकालें, और f7/f2 पर शहमात के खतरे पर नज़र रखें।",
            practicePromptEn = "Black threatens Qxf2#! Defend f2 and attack the Queen with g2-g3 or Qe2.",
            practicePromptHi = "काला Qxf2# की धमकी दे रहा है! g2-g3 या Qe2 चलकर f2 को बचाएं।",
            fen = "r1b1k1nr/pppp1ppp/2n5/2b1p3/2B1P2q/3P4/PPP2PPP/RNBQK1NR w KQkq - 1 4",
            acceptedMovesUci = listOf("g2g3", "d1e2", "d1f3")
        )
    )
}

object AchievementCatalog {
    const val FIRST_VICTORY = "first_victory"
    const val FIRST_CHECKMATE = "first_checkmate"
    const val FIVE_WINS = "five_wins"
    const val TEN_WINS = "ten_wins"
    const val PUZZLE_MASTER = "puzzle_master"
    const val WINNING_STREAK = "winning_streak"
    const val BEAT_EXPERT_COMPUTER = "beat_expert_computer"
    const val COMPLETE_ALL_LESSONS = "complete_all_lessons"

    val allAchievements: List<AchievementDef> = listOf(
        AchievementDef(
            id = FIRST_VICTORY,
            titleEn = "First Victory",
            titleHi = "पहली जीत",
            descEn = "Win your very first chess match.",
            descHi = "अपना पहला शतरंज मैच जीतें।",
            iconKey = "trophy"
        ),
        AchievementDef(
            id = FIRST_CHECKMATE,
            titleEn = "First Checkmate",
            titleHi = "पहली शहमात",
            descEn = "Deliver checkmate to win a match.",
            descHi = "शहमात देकर कोई मैच जीतें।",
            iconKey = "crown"
        ),
        AchievementDef(
            id = FIVE_WINS,
            titleEn = "Five Wins",
            titleHi = "पाँच जीत",
            descEn = "Achieve 5 total victories.",
            descHi = "कुल 5 मैच जीतें।",
            iconKey = "star"
        ),
        AchievementDef(
            id = TEN_WINS,
            titleEn = "Ten Wins",
            titleHi = "दस जीत",
            descEn = "Achieve 10 total victories.",
            descHi = "कुल 10 मैच जीतें।",
            iconKey = "medal"
        ),
        AchievementDef(
            id = PUZZLE_MASTER,
            titleEn = "Puzzle Master",
            titleHi = "पहेली मास्टर",
            descEn = "Solve at least 10 tactical puzzles.",
            descHi = "कम से कम 10 रणनीतिक पहेलियाँ हल करें।",
            iconKey = "puzzle"
        ),
        AchievementDef(
            id = WINNING_STREAK,
            titleEn = "Winning Streak",
            titleHi = "जीत का सिलसिला",
            descEn = "Win 3 games in a row.",
            descHi = "लगातार 3 मैच जीतें।",
            iconKey = "fire"
        ),
        AchievementDef(
            id = BEAT_EXPERT_COMPUTER,
            titleEn = "Beat Expert Computer",
            titleHi = "एक्सपर्ट कंप्यूटर को हराएं",
            descEn = "Defeat the local engine on Expert difficulty.",
            descHi = "एक्सपर्ट स्तर पर कंप्यूटर को हराएं।",
            iconKey = "cpu"
        ),
        AchievementDef(
            id = COMPLETE_ALL_LESSONS,
            titleEn = "Grandmaster Scholar",
            titleHi = "शतरंज विद्वान",
            descEn = "Complete all 9 beginner interactive lessons.",
            descHi = "सभी 9 शुरुआती इंटरैक्टिव पाठ पूरे करें।",
            iconKey = "school"
        )
    )
}
