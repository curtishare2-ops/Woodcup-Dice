package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MatchRoom
import com.example.data.MatchStatus
import com.example.data.PlayerProfile
import com.example.ui.components.BrassEmbossedButton
import com.example.ui.components.CarvedWoodButton
import com.example.ui.components.TabletopFeltBackground
import com.example.ui.components.WoodPlankSurface
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.FeltEmerald
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.WalnutDeep
import com.example.viewmodel.LobbyUiState
import com.example.viewmodel.MultiplayerViewModel

@Composable
fun MultiplayerLobbyScreen(
    viewModel: MultiplayerViewModel,
    onBack: () -> Unit,
    onEnterMatch: (MatchRoom) -> Unit,
) {
    BackHandler(onBack = onBack)

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val openLobbiesState by viewModel.openLobbiesState.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatchesState.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    var roomCodeInput by remember { mutableStateOf("") }

    TabletopFeltBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top plank header
            WoodPlankSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                cornerRadius = 16.dp,
                borderColor = BrassDeep,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("multiplayer_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to home lobby",
                            tint = BrassBright,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Multiplayer Lobby",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrassBright,
                        )
                        Text(
                            text = viewModel.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Player stats strip
                item {
                    val profile: PlayerProfile? = (profileState as? LobbyUiState.Success)?.data
                    WoodPlankSurface(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatChip(label = "WINS", value = (profile?.wins ?: 0L).toString())
                            StatChip(label = "MATCHES", value = (profile?.gamesPlayed ?: 0L).toString())
                            StatChip(label = "BEST", value = (profile?.highScore ?: 0L).toString())
                        }
                    }
                }

                // Create / Join controls
                item {
                    WoodPlankSurface(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        borderColor = BrassPrimary,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            BrassEmbossedButton(
                                onClick = { viewModel.createMatch(onEnterMatch) },
                                enabled = !actionBusy,
                                testTag = "create_match_button",
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (actionBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = WalnutDeep,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Create New Table")
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = roomCodeInput,
                                    onValueChange = { raw ->
                                        roomCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                        viewModel.clearError()
                                    },
                                    label = { Text("Room Code") },
                                    placeholder = { Text("e.g. K7M2P9") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrassPrimary,
                                        unfocusedBorderColor = CedarTrim,
                                        focusedLabelColor = BrassBright,
                                        unfocusedLabelColor = ParchmentMid.copy(alpha = 0.8f),
                                        focusedTextColor = ParchmentLight,
                                        unfocusedTextColor = ParchmentLight,
                                        cursorColor = BrassBright,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("room_code_input"),
                                )
                                CarvedWoodButton(
                                    onClick = { viewModel.joinMatchByCode(roomCodeInput, onEnterMatch) },
                                    enabled = !actionBusy && roomCodeInput.length == 6,
                                    testTag = "join_by_code_button",
                                    borderColor = BrassPrimary,
                                ) {
                                    Text("Join")
                                }
                            }

                            actionError?.let { err ->
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFB4AB),
                                )
                            }
                        }
                    }
                }

                // My Active / Waiting Matches
                val myRooms = (myMatchesState as? LobbyUiState.Success)?.data.orEmpty()
                if (myRooms.isNotEmpty()) {
                    item {
                        Text(
                            text = "YOUR TABLES",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassBright,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                    items(myRooms, key = { "mine_${it.id}" }) { room ->
                        RoomCard(
                            room = room,
                            currentUserId = viewModel.currentUserId,
                            ctaLabel = if (room.statusEnum() == MatchStatus.WAITING) "Wait" else "Resume",
                            enabled = !actionBusy,
                            onAction = { onEnterMatch(room) },
                        )
                    }
                }

                // Open Public Lobbies
                item {
                    Text(
                        text = "OPEN TABLES",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassBright,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }

                when (val s = openLobbiesState) {
                    is LobbyUiState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = BrassBright)
                        }
                    }
                    is LobbyUiState.Error -> item {
                        WoodPlankSurface(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = s.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFB4AB),
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    is LobbyUiState.Success -> {
                        val joinable = s.data.filter { it.hostId != viewModel.currentUserId }
                        if (joinable.isEmpty()) {
                            item {
                                WoodPlankSurface(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = BrassPrimary.copy(alpha = 0.7f),
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "No open tables right now",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ParchmentLight,
                                        )
                                        Text(
                                            text = "Create a table above and share the 6-character code!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ParchmentMid.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }
                        } else {
                            items(joinable, key = { "open_${it.id}" }) { room ->
                                RoomCard(
                                    room = room,
                                    currentUserId = viewModel.currentUserId,
                                    ctaLabel = "Join",
                                    enabled = !actionBusy,
                                    onAction = { viewModel.joinMatchById(room.id, onEnterMatch) },
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = BrassBright,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentMid.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun RoomCard(
    room: MatchRoom,
    currentUserId: String,
    ctaLabel: String,
    enabled: Boolean,
    onAction: () -> Unit,
) {
    val isHost = room.hostId == currentUserId
    val subtitle = when {
        room.statusEnum() == MatchStatus.ACTIVE -> {
            val opponent = if (isHost) room.guestName ?: "Guest" else room.hostName
            "vs $opponent • Round ${room.roundNumber}/13"
        }
        isHost -> "Code ${room.roomCode} • Waiting for opponent"
        else -> "Code ${room.roomCode} • Hosted by ${room.hostName}"
    }
    WoodPlankSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FeltEmerald.copy(alpha = 0.55f))
                    .border(1.dp, BrassDeep, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = BrassBright,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.hostName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentMid.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            CarvedWoodButton(
                onClick = onAction,
                enabled = enabled,
                borderColor = BrassPrimary,
                testTag = "room_action_${room.roomCode}",
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(ctaLabel)
            }
        }
    }
}
