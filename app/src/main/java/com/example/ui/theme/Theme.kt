package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaLimePrimary,
    onPrimary = ArenaOnLime,
    primaryContainer = Color(0xFF2B4308),
    onPrimaryContainer = Color(0xFFD9F99D),
    secondary = ArenaGoldAccent,
    onSecondary = ArenaOnGold,
    secondaryContainer = Color(0xFF452C03),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = ArenaInfo,
    onTertiary = Color(0xFF041C2C),
    background = ArenaBackgroundDark,
    onBackground = ArenaTextPrimaryDark,
    surface = ArenaSurfaceDark,
    onSurface = ArenaTextPrimaryDark,
    surfaceVariant = ArenaSurfaceVariantDark,
    onSurfaceVariant = ArenaTextSecondaryDark,
    surfaceContainerLowest = Color(0xFF0B1120),
    surfaceContainerLow = Color(0xFF162033),
    surfaceContainer = ArenaSurfaceDark,
    surfaceContainerHigh = ArenaSurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF334155),
    outline = ArenaOutlineDark,
    outlineVariant = Color(0xFF243044),
    error = ArenaError,
    onError = Color.White
)

private val ArenaLightColorScheme = lightColorScheme(
    primary = ArenaLimeDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECFCCB),
    onPrimaryContainer = Color(0xFF1A2E05),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = ArenaBackgroundLight,
    onBackground = ArenaTextPrimaryLight,
    surface = ArenaSurfaceLight,
    onSurface = ArenaTextPrimaryLight,
    surfaceVariant = ArenaSurfaceVariantLight,
    onSurfaceVariant = ArenaTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = ArenaSurfaceLight,
    surfaceContainerHigh = ArenaSurfaceVariantLight,
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = ArenaOutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChessArenaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ArenaDarkColorScheme else ArenaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ArenaShapes,
        content = content
    )
}
