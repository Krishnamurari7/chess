package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core ChessArena365 Dark Palette
val ArenaBackgroundDark = Color(0xFF0F172A)
val ArenaSurfaceDark = Color(0xFF1E293B)
val ArenaSurfaceVariantDark = Color(0xFF283548)
val ArenaOutlineDark = Color(0xFF334155)
val ArenaLimePrimary = Color(0xFF84CC16)
val ArenaLimeDark = Color(0xFF65A30D)
val ArenaOnLime = Color(0xFF0A1402)
val ArenaGoldAccent = Color(0xFFF59E0B)
val ArenaOnGold = Color(0xFF1C1100)
val ArenaTextPrimaryDark = Color(0xFFF8FAFC)
val ArenaTextSecondaryDark = Color(0xFF94A3B8)
val ArenaError = Color(0xFFEF4444)
val ArenaInfo = Color(0xFF38BDF8)

// Light Mode Palette
val ArenaBackgroundLight = Color(0xFFF1F5F9)
val ArenaSurfaceLight = Color(0xFFFFFFFF)
val ArenaSurfaceVariantLight = Color(0xFFE2E8F0)
val ArenaOutlineLight = Color(0xFFCBD5E1)
val ArenaTextPrimaryLight = Color(0xFF0F172A)
val ArenaTextSecondaryLight = Color(0xFF475569)

// Chessboard Theme Palettes
enum class BoardTheme(
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val selectedSquare: Color
) {
    TOURNAMENT(
        displayName = "Tournament Green",
        lightSquare = Color(0xFFEBECD0),
        darkSquare = Color(0xFF779556),
        lastMoveLight = Color(0xFFF6F669),
        lastMoveDark = Color(0xFFBACA2B),
        selectedSquare = Color(0xAA84CC16)
    ),
    WALNUT(
        displayName = "Royal Walnut",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        lastMoveLight = Color(0xFFF7EC7A),
        lastMoveDark = Color(0xFFDAC34B),
        selectedSquare = Color(0xAAF59E0B)
    ),
    MIDNIGHT(
        displayName = "Midnight Slate",
        lightSquare = Color(0xFFDEE3E6),
        darkSquare = Color(0xFF5B738A),
        lastMoveLight = Color(0xFF93C5FD),
        lastMoveDark = Color(0xFF3B82F6),
        selectedSquare = Color(0xAA38BDF8)
    ),
    EMERALD_DARK(
        displayName = "Obsidian Emerald",
        lightSquare = Color(0xFFD1FAE5),
        darkSquare = Color(0xFF1E5E4B),
        lastMoveLight = Color(0xFFBEF264),
        lastMoveDark = Color(0xFF65A30D),
        selectedSquare = Color(0xAA84CC16)
    )
}

enum class PieceStyle(val displayName: String) {
    ROYAL_3D("3D Royal Gold"),
    CLASSIC("Classic Staunton"),
    MODERN("Modern Minimal"),
    ROYAL_GOLD("Royal Gold 2D")
}
