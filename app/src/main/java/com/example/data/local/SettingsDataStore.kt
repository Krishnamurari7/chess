package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.ui.theme.BoardTheme
import com.example.ui.theme.PieceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chessSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chessarena365_prefs"
)

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val darkTheme: Boolean = true,
    val boardTheme: BoardTheme = BoardTheme.TOURNAMENT,
    val pieceStyle: PieceStyle = PieceStyle.ROYAL_3D,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showLegalMoves: Boolean = true,
    val showCoordinates: Boolean = true,
    val animationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val guestName: String = "Guest Player"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val PIECE_STYLE = stringPreferencesKey("piece_style_v2")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_LEGAL_MOVES = booleanPreferencesKey("show_legal_moves")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val GUEST_NAME = stringPreferencesKey("guest_name")
    }

    val settingsFlow: Flow<AppSettings> = context.chessSettingsDataStore.data.map { prefs ->
        val boardTheme = prefs[Keys.BOARD_THEME]?.let { name ->
            BoardTheme.entries.firstOrNull { it.name == name }
        } ?: BoardTheme.TOURNAMENT
        val pieceStyle = prefs[Keys.PIECE_STYLE]?.let { name ->
            PieceStyle.entries.firstOrNull { it.name == name }
        } ?: PieceStyle.ROYAL_3D
        val lang = prefs[Keys.LANGUAGE]?.let { code ->
            AppLanguage.entries.firstOrNull { it.code == code }
        } ?: AppLanguage.ENGLISH

        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            boardTheme = boardTheme,
            pieceStyle = pieceStyle,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            showLegalMoves = prefs[Keys.SHOW_LEGAL_MOVES] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            language = lang,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            guestName = prefs[Keys.GUEST_NAME] ?: "Guest Player"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setBoardTheme(theme: BoardTheme) {
        context.chessSettingsDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun setPieceStyle(style: PieceStyle) {
        context.chessSettingsDataStore.edit { it[Keys.PIECE_STYLE] = style.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setShowLegalMoves(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.SHOW_LEGAL_MOVES] = enabled }
    }

    suspend fun setShowCoordinates(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.SHOW_COORDINATES] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.chessSettingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.chessSettingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setGuestName(name: String) {
        val sanitized = name.trim().take(40).ifBlank { "Guest Player" }
        context.chessSettingsDataStore.edit { it[Keys.GUEST_NAME] = sanitized }
    }
}
