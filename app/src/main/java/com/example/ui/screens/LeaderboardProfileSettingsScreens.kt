package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.chess.content.AchievementCatalog
import com.example.chess.engine.RatingCategory
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.local.AppSettings
import com.example.data.local.LocalAchievementEntity
import com.example.data.local.LocalGameEntity
import com.example.data.remote.GoogleSignInButton
import com.example.data.remote.UserProfileDto
import com.example.ui.theme.BoardTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PieceStyle
import com.example.ui.viewmodel.LeaderboardUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ==================== LEADERBOARD SCREEN ====================

@Composable
fun LeaderboardScreen(
    isSignedIn: Boolean,
    currentUid: String?,
    state: LeaderboardUiState,
    onSelectCategory: (RatingCategory) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val categories = listOf(RatingCategory.BULLET, RatingCategory.BLITZ, RatingCategory.RAPID)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Global Leaderboard", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "Verified rated Elo rankings • Separate Bullet, Blitz & Rapid",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSignedIn) {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("leaderboard_refresh")) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh rankings")
                        }
                    }
                }
            }

            if (!isSignedIn) {
                item {
                    OnlineAuthGateCard(
                        title = "Sign In to View Global Rankings",
                        description = "Leaderboards are populated exclusively from verified Cloud Firestore player ratings. Sign in with Google to view live rankings and climb the Elo ladder.",
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError
                    )
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = state.category == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat.displayName) },
                                modifier = Modifier.testTag("lb_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                if (state.isLoading && state.entries.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (state.error != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else if (state.entries.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No ranked players yet", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Play rated online games to appear on the global Elo leaderboard.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(state.entries, key = { _, item -> item.userId }) { idx, entry ->
                        val rank = idx + 1
                        val rating = when (state.category) {
                            RatingCategory.BULLET -> entry.bulletRating
                            RatingCategory.BLITZ -> entry.blitzRating
                            else -> entry.rapidRating
                        }
                        val isMe = entry.userId == currentUid
                        val rankColor = when (rank) {
                            1 -> Color(0xFFF59E0B)
                            2 -> Color(0xFF94A3B8)
                            3 -> Color(0xFFD97706)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isMe) 1.5.dp else 1.dp,
                                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = rankColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(42.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.displayName + if (isMe) " (You)" else "",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "@${entry.username}${entry.country?.let { " • $it" } ?: ""} • ${entry.wins}W ${entry.losses}L ${entry.draws}D",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "$rating",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (state.entries.size >= state.limit.toInt()) {
                        item {
                            OutlinedButton(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Load More Rankings")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== PROFILE & ACHIEVEMENTS SCREEN ====================

@Composable
fun ProfileScreen(
    settings: AppSettings,
    isSignedIn: Boolean,
    userProfile: UserProfileDto?,
    completedGames: List<LocalGameEntity>,
    unlockedAchievements: List<LocalAchievementEntity>,
    onUpdateProfile: (String, String, String?) -> Unit,
    onOpenSettings: () -> Unit,
    onReplayGame: (LocalGameEntity) -> Unit,
    onSignOut: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    // Compute genuine stats from Firestore profile (if signed in) or local Room games (if guest)
    val totalGames = userProfile?.totalMatches?.toInt() ?: completedGames.size
    val wins = userProfile?.wins?.toInt() ?: completedGames.count { it.result == "WIN" }
    val losses = userProfile?.losses?.toInt() ?: completedGames.count { it.result == "LOSS" }
    val draws = userProfile?.draws?.toInt() ?: completedGames.count { it.result == "DRAW" }
    val winPct = if (totalGames > 0) ((wins * 100.0) / totalGames).toInt() else 0
    val bestStreak = userProfile?.bestStreak?.toInt() ?: computeLocalBestStreak(completedGames)
    val unlockedSet = remember(unlockedAchievements) { unlockedAchievements.map { it.achievementId }.toSet() }
    val displayName = userProfile?.displayName ?: settings.guestName
    val joinDateStr = userProfile?.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(it)
    } ?: "Local Guest"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(AppStrings.get("profile_title", settings.language), style = MaterialTheme.typography.headlineLarge)
                    Row {
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("profile_edit_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit profile")
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                }
            }

            // Profile Identity Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!userProfile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userProfile.avatarUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayName.firstOrNull()?.uppercase() ?: "P",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    text = if (userProfile != null) "@${userProfile.username}${userProfile.country?.let { " • $it" } ?: ""}" else "Offline Guest Account",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Member since: $joinDateStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Ratings Row
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill("Bullet", "${userProfile?.bulletRating ?: 1200}", Modifier.weight(1f))
                            StatPill("Blitz", "${userProfile?.blitzRating ?: 1200}", Modifier.weight(1f))
                            StatPill("Rapid", "${userProfile?.rapidRating ?: 1200}", Modifier.weight(1f))
                        }

                        // Record Row
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill("Matches", "$totalGames", Modifier.weight(1f))
                            StatPill("Win %", "$winPct%", Modifier.weight(1f))
                            StatPill("W-L-D", "$wins-$losses-$draws", Modifier.weight(1f))
                            StatPill("Streak", "$bestStreak", Modifier.weight(1f))
                        }

                        if (!isSignedIn) {
                            GoogleSignInButton(
                                label = "Sign in with Google to Sync Profile",
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = onAuthError
                            )
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.fillMaxWidth().testTag("profile_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            // Achievements Grid
            item {
                Text(
                    text = "${AppStrings.get("achievements", settings.language)} (${unlockedSet.size}/${AchievementCatalog.allAchievements.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(AchievementCatalog.allAchievements, key = { it.id }) { ach ->
                val isUnlocked = ach.id in unlockedSet
                val isHindi = settings.language == AppLanguage.HINDI
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isHindi) ach.titleHi else ach.titleEn, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isHindi) ach.descHi else ach.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isUnlocked) "Unlocked" else "Locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Game History
            item {
                Text("Game History (${completedGames.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (completedGames.isEmpty()) {
                item {
                    Text(
                        text = AppStrings.get("no_recent_games", settings.language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(completedGames, key = { it.id }) { g ->
                    GameHistoryRowCard(game = g, onClick = { onReplayGame(g) })
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditDialog) {
        var editUsername by remember { mutableStateOf(userProfile?.username ?: "guest_player") }
        var editDisplay by remember { mutableStateOf(displayName) }
        var editCountry by remember { mutableStateOf(userProfile?.country ?: "") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editDisplay,
                        onValueChange = { editDisplay = it.take(50) },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    if (isSignedIn) {
                        OutlinedTextField(
                            value = editUsername,
                            onValueChange = { editUsername = it.take(30) },
                            label = { Text("Username (3-30 chars)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editCountry,
                            onValueChange = { editCountry = it.take(50) },
                            label = { Text("Country (Optional)") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(editUsername, editDisplay, editCountry.ifBlank { null })
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun computeLocalBestStreak(games: List<LocalGameEntity>): Int {
    var best = 0
    var cur = 0
    for (g in games.sortedBy { it.updatedAtMillis }) {
        if (g.result == "WIN") {
            cur++
            if (cur > best) best = cur
        } else {
            cur = 0
        }
    }
    return best
}

// ==================== SETTINGS SCREEN ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    isSignedIn: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onBoardThemeChange: (BoardTheme) -> Unit,
    onPieceStyleChange: (PieceStyle) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onLegalMovesChange: (Boolean) -> Unit,
    onCoordinatesChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(AppStrings.get("settings_title", settings.language), style = MaterialTheme.typography.headlineLarge)
                }
            }

            // Appearance & Board
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Appearance & Board", style = MaterialTheme.typography.titleMedium)
                        SettingsToggleRow("Dark Mode", settings.darkTheme, onDarkThemeChange, "toggle_dark_theme")

                        Text("Chessboard Theme", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BoardTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = settings.boardTheme == theme,
                                    onClick = { onBoardThemeChange(theme) },
                                    label = { Text(theme.displayName) }
                                )
                            }
                        }

                        Text("Chess Piece Style", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PieceStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.pieceStyle == style,
                                    onClick = { onPieceStyleChange(style) },
                                    label = { Text(style.displayName) }
                                )
                            }
                        }
                    }
                }
            }

            // Gameplay & Feedback
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Gameplay & Feedback", style = MaterialTheme.typography.titleMedium)
                        SettingsToggleRow("Sound Effects", settings.soundEnabled, onSoundChange, "toggle_sound")
                        SettingsToggleRow("Vibration / Haptics", settings.hapticsEnabled, onHapticsChange, "toggle_haptics")
                        SettingsToggleRow("Legal Move Indicators", settings.showLegalMoves, onLegalMovesChange, "toggle_legal_moves")
                        SettingsToggleRow("Board Coordinates (a-h, 1-8)", settings.showCoordinates, onCoordinatesChange, "toggle_coords")
                        SettingsToggleRow("Board Animations", settings.animationsEnabled, onAnimationsChange, "toggle_animations")
                        SettingsToggleRow("Match Notifications", settings.notificationsEnabled, onNotificationsChange, "toggle_notifications")
                    }
                }
            }

            // Language
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Language / भाषा", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("settings_lang_${lang.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Legal, Support & About
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Legal & About", style = MaterialTheme.typography.titleMedium)
                        SettingsLinkRow("Privacy Policy") {
                            infoDialogTitle = "Privacy Policy"
                            infoDialogBody = "ChessArena365 (Codehubpro) stores offline games locally on your device. If you sign in with Google, your private email is isolated in owner-only Cloud Firestore records and is never shown publicly. You may delete your account and associated data at any time from Settings."
                        }
                        HorizontalDivider()
                        SettingsLinkRow("Terms & Conditions") {
                            infoDialogTitle = "Terms & Conditions"
                            infoDialogBody = "ChessArena365 is provided for fair-play recreational and competitive chess. No real-money wagering, paid ads, or unauthorized third-party engines are permitted in rated online play."
                        }
                        HorizontalDivider()
                        SettingsLinkRow("Contact Support") {
                            infoDialogTitle = "Contact Support"
                            infoDialogBody = "Codehubpro\nSupport Email: support@codehubpro.com\nPackage ID: com.codehubpro.chessarena365"
                        }
                        HorizontalDivider()
                        SettingsLinkRow("About ChessArena365 • v1.0.0+1") {
                            infoDialogTitle = "About ChessArena365"
                            infoDialogBody = "ChessArena365 v1.0.0+1\nDeveloped by Codehubpro\n\nIncludes full FIDE chess rules, offline Alpha-Beta chess engine, 32 tactical puzzles, bilingual EN/HI interactive lessons, Room local persistence, and Firebase Cloud Firestore multiplayer."
                        }
                    }
                }
            }

            // Account Deletion
            item {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_delete_account")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSignedIn) "Delete Account & All Data" else "Clear All Local Data")
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) { Text("Close") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isSignedIn) "Delete Account?" else "Clear Local Data?") },
            text = {
                Text(
                    if (isSignedIn) "This permanently deletes your Firestore profile, leaderboard entry, synced game history, and local progress, then signs you out."
                    else "This permanently deletes all local game history, puzzle progress, and achievements on this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun SettingsLinkRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text("View", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
