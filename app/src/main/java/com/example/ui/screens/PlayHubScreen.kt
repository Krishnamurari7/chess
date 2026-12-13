package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ColorChoice
import com.example.chess.engine.ComputerAiEngine
import com.example.chess.engine.DifficultyLevel
import com.example.chess.engine.INITIAL_FEN
import com.example.chess.engine.TimeControl
import com.example.data.remote.GoogleSignInButton
import com.example.data.remote.OnlineGameDto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayHubScreen(
    initialTab: Int = 0,
    isSignedIn: Boolean,
    activeOnlineGames: List<OnlineGameDto>,
    onStartComputer: (ColorChoice, DifficultyLevel, TimeControl, String) -> Unit,
    onStartOffline2P: (String, String, TimeControl, Boolean, String) -> Unit,
    onQuickMatchOnline: (TimeControl) -> Unit,
    onCreatePrivateRoom: (TimeControl) -> Unit,
    onJoinPrivateRoom: (String) -> Unit,
    onResumeOnlineGame: (OnlineGameDto) -> Unit,
    onImportPgnReplay: (String) -> Boolean,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Computer", "Offline 2P", "Online", "FEN / PGN")

    // Shared configuration states
    var colorChoice by remember { mutableStateOf(ColorChoice.WHITE) }
    var difficulty by remember { mutableStateOf(DifficultyLevel.INTERMEDIATE) }
    var timeControl by remember { mutableStateOf(TimeControl.BLITZ_5_0) }

    // Offline 2P states
    var whitePlayerName by remember { mutableStateOf("White Player") }
    var blackPlayerName by remember { mutableStateOf("Black Player") }
    var autoFlipBoard by remember { mutableStateOf(true) }

    // Online room join code
    var roomCodeInput by remember { mutableStateOf("") }

    // FEN / PGN import
    var fenInput by remember { mutableStateOf(INITIAL_FEN) }
    var pgnInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Sleek Segmented Pill Tab Selector
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val isSelected = selectedTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { selectedTab = idx }
                                .testTag("play_tab_$idx")
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    // ==================== 0. PLAY COMPUTER ====================
                    0 -> {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                        RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = ComputerAiEngine.ENGINE_LABEL,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "100% offline • No internet or AI API required • Background search",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text("Play As", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColorChoice.entries.forEach { choice ->
                                    val isSelected = colorChoice == choice
                                    Surface(
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (isSelected) 1.8.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { colorChoice = choice }
                                            .testTag("color_${choice.name.lowercase()}")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                                        ) {
                                            when (choice) {
                                                ColorChoice.WHITE -> Image(
                                                    painter = painterResource(id = R.drawable.piece_3d_wk),
                                                    contentDescription = "White",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(38.dp)
                                                )
                                                ColorChoice.BLACK -> Image(
                                                    painter = painterResource(id = R.drawable.piece_3d_bk),
                                                    contentDescription = "Black",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(38.dp)
                                                )
                                                ColorChoice.RANDOM -> Box(
                                                    modifier = Modifier.size(38.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Shuffle,
                                                        contentDescription = "Random",
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = choice.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("Engine Difficulty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DifficultyLevel.entries.forEachIndexed { idx, level ->
                                    val selected = difficulty == level
                                    val tierBars = idx + 1
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = if (selected) 1.8.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { difficulty = level }
                                            .testTag("diff_${level.key.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (selected) Brush.horizontalGradient(
                                                        colors = listOf(
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                            Color.Transparent
                                                        )
                                                    ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                )
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = level.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Depth ${level.searchDepth} • Local Alpha-Beta",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "~${level.approxElo} Elo",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    for (bar in 1..5) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(width = 10.dp, height = 5.dp)
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(
                                                                    if (bar <= tierBars) {
                                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.surfaceVariant
                                                                    }
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            TimeControlSelectorSection(
                                selected = timeControl,
                                onSelect = { timeControl = it }
                            )
                        }

                        item {
                            Button(
                                onClick = { onStartComputer(colorChoice, difficulty, timeControl, INITIAL_FEN) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("launch_computer_game_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Match vs ${difficulty.displayName}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // ==================== 1. OFFLINE TWO PLAYER ====================
                    1 -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Pass & Play Setup", style = MaterialTheme.typography.titleLarge)
                                    }
                                    OutlinedTextField(
                                        value = whitePlayerName,
                                        onValueChange = { whitePlayerName = it.take(30) },
                                        label = { Text("White Player Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("offline_white_name")
                                    )
                                    OutlinedTextField(
                                        value = blackPlayerName,
                                        onValueChange = { blackPlayerName = it.take(30) },
                                        label = { Text("Black Player Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("offline_black_name")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Auto-Flip Board", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Automatically rotate board after every move",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = autoFlipBoard,
                                            onCheckedChange = { autoFlipBoard = it },
                                            modifier = Modifier.testTag("offline_auto_flip_switch")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            TimeControlSelectorSection(selected = timeControl, onSelect = { timeControl = it })
                        }

                        item {
                            Button(
                                onClick = {
                                    onStartOffline2P(whitePlayerName, blackPlayerName, timeControl, autoFlipBoard, INITIAL_FEN)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("launch_offline_2p_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Offline Two-Player Match", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // ==================== 2. REAL-TIME ONLINE MULTIPLAYER ====================
                    2 -> {
                        if (!isSignedIn) {
                            item {
                                OnlineAuthGateCard(
                                    title = "Sign In for Online Multiplayer",
                                    description = "Sign in with Google to play real-time rated matches, create private rooms with shareable codes, sync your profile, and compete on live leaderboards.",
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                            }
                        } else {
                            item {
                                TimeControlSelectorSection(selected = timeControl, onSelect = { timeControl = it })
                            }

                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Quick Matchmaking (Rated)", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(
                                            text = "Joins an open waiting opponent on Cloud Firestore or opens a live rated table for ${timeControl.label}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { onQuickMatchOnline(timeControl) },
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_quick_match_button")
                                        ) {
                                            Text("Find Rated Match (${timeControl.label})")
                                        }
                                    }
                                }
                            }

                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Private Friend Room (Unrated)", style = MaterialTheme.typography.titleMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onCreatePrivateRoom(timeControl) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("online_create_room_button")
                                        ) {
                                            Text("Create Private Room & Get Code")
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = roomCodeInput,
                                                onValueChange = { roomCodeInput = it.uppercase().take(8) },
                                                label = { Text("Room Code") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f).testTag("online_room_code_input")
                                            )
                                            Button(
                                                onClick = { onJoinPrivateRoom(roomCodeInput) },
                                                enabled = roomCodeInput.trim().length >= 4,
                                                modifier = Modifier.height(54.dp).testTag("online_join_room_button")
                                            ) {
                                                Text("Join")
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeOnlineGames.isNotEmpty()) {
                                item {
                                    Text("Active & Waiting Online Games", style = MaterialTheme.typography.titleMedium)
                                }
                                items(activeOnlineGames, key = { it.id }) { g ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onResumeOnlineGame(g) }
                                            .testTag("resume_online_${g.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "${g.whiteName} vs ${g.blackName.ifBlank { "Waiting for opponent…" }}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Code: ${g.roomCode} • ${TimeControl.fromKey(g.timeControlKey).label} • ${g.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "Resume",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==================== 3. FEN / PGN IMPORT ====================
                    3 -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Import FEN Position", style = MaterialTheme.typography.titleMedium)
                                    }
                                    OutlinedTextField(
                                        value = fenInput,
                                        onValueChange = { fenInput = it; importError = null },
                                        label = { Text("FEN String") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth().testTag("import_fen_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (ChessEngine.parseFen(fenInput) != null) {
                                                    onStartComputer(ColorChoice.WHITE, difficulty, TimeControl.UNLIMITED, fenInput)
                                                } else {
                                                    importError = "Invalid FEN string. Check piece placement and turn fields."
                                                }
                                            },
                                            modifier = Modifier.weight(1f).testTag("play_fen_vs_engine")
                                        ) {
                                            Text("Play vs Engine")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (ChessEngine.parseFen(fenInput) != null) {
                                                    onStartOffline2P("White", "Black", TimeControl.UNLIMITED, false, fenInput)
                                                } else {
                                                    importError = "Invalid FEN string."
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Play 2P")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Import PGN for Game Replay", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = pgnInput,
                                        onValueChange = { pgnInput = it; importError = null },
                                        label = { Text("Paste PGN (e.g. 1. e4 e5 2. Nf3 Nc6 3. Bb5)") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("import_pgn_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (!onImportPgnReplay(pgnInput)) {
                                                importError = "Could not parse PGN. Ensure legal SAN moves are provided."
                                            }
                                        },
                                        enabled = pgnInput.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().testTag("import_pgn_button")
                                    ) {
                                        Text("Load PGN Replay")
                                    }
                                    if (importError != null) {
                                        Text(
                                            text = importError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeControlSelectorSection(
    selected: TimeControl,
    onSelect: (TimeControl) -> Unit
) {
    Column {
        Text("Time Control", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimeControl.entries.forEach { tc ->
                FilterChip(
                    selected = selected == tc,
                    onClick = { onSelect(tc) },
                    label = { Text("${tc.category.displayName.take(3)} ${tc.label}") },
                    modifier = Modifier.testTag("tc_${tc.key.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun OnlineAuthGateCard(
    title: String,
    description: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = "Cloud authentication",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            GoogleSignInButton(
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }
    }
}
