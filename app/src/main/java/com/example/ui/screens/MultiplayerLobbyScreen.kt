package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MatchRoom
import com.example.data.MatchStatus
import com.example.data.PlayerProfile
import com.example.ui.components.BrassEmbossedButton
import com.example.ui.components.CarvedWoodButton
import com.example.ui.components.FriendsPanel
import com.example.ui.components.IncomingInviteBanner
import com.example.ui.components.MahoganyParlorBackdrop
import com.example.ui.components.PlankButtonVariant
import com.example.ui.components.PrivateRoomWaitingCard
import com.example.ui.components.RivetedPlankButton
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
import com.example.viewmodel.SocialViewModel

@Composable
fun MultiplayerLobbyScreen(
    viewModel: MultiplayerViewModel,
    socialViewModel: SocialViewModel,
    onBack: () -> Unit,
    onEnterMatch: (MatchRoom) -> Unit,
) {
    BackHandler(onBack = onBack)

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val openLobbiesState by viewModel.openLobbiesState.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatchesState.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val friends by socialViewModel.friends.collectAsStateWithLifecycle()
    val incomingInvites by socialViewModel.incomingInvites.collectAsStateWithLifecycle()
    val pendingOutgoingInvite by socialViewModel.pendingOutgoingInvite.collectAsStateWithLifecycle()
    val lookupFeedback by socialViewModel.lookupFeedback.collectAsStateWithLifecycle()
    val socialBusy by socialViewModel.busy.collectAsStateWithLifecycle()
    val socialToast by socialViewModel.toastMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rooms, 1 = Friends
    var roomCodeInput by remember { mutableStateOf("") }
    var trackedWaitingRoomId by remember { mutableStateOf<String?>(null) }

    val myRooms = (myMatchesState as? LobbyUiState.Success)?.data.orEmpty()
    val activeWaitingRoom = myRooms.firstOrNull {
        it.hostId == viewModel.currentUserId && it.statusEnum() == MatchStatus.WAITING
    }
    val pendingBadgeCount = friends.count { it.isIncomingRequest } + incomingInvites.size

    // Automatically launch into the 3D match when a friend joins our waiting room!
    LaunchedEffect(myRooms, trackedWaitingRoomId) {
        val waitingId = trackedWaitingRoomId ?: return@LaunchedEffect
        val joined = myRooms.firstOrNull { it.id == waitingId && it.statusEnum() == MatchStatus.ACTIVE }
        if (joined != null) {
            trackedWaitingRoomId = null
            onEnterMatch(joined)
        }
    }

    MahoganyParlorBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top carved plank header
            WoodPlankSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                cornerRadius = 16.dp,
                borderColor = BrassDeep,
                showRivets = true,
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
                            contentDescription = "Back to main menu",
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
                            text = "${viewModel.displayName} • ${socialViewModel.friendCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CarvedWoodButton(
                        onClick = { selectedTab = if (selectedTab == 1) 0 else 1 },
                        borderColor = BrassBright,
                        testTag = "multiplayer_header_friends_button",
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Rounded.Groups else Icons.Rounded.PersonAdd,
                            contentDescription = "Open Friends & Codes",
                            tint = BrassBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (selectedTab == 1) "Rooms" else "Friends",
                            color = BrassBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Segmented wooden tab switcher: Rooms | Friends & Codes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LobbyTabPill(
                    label = "Rooms",
                    selected = selectedTab == 0,
                    badgeCount = 0,
                    testTag = "lobby_tab_rooms",
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                LobbyTabPill(
                    label = "Friends & Codes",
                    selected = selectedTab == 1,
                    badgeCount = pendingBadgeCount,
                    testTag = "lobby_tab_friends",
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Transient social feedback toast
            socialToast?.let { msg ->
                WoodPlankSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                    cornerRadius = 12.dp,
                    borderColor = BrassBright,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassBright,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Dismiss",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMid,
                            modifier = Modifier
                                .clickable { socialViewModel.clearToast() }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (selectedTab == 1) {
                // FRIENDS TAB
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    FriendsPanel(
                        friendCode = socialViewModel.friendCode,
                        isPreviewMode = socialViewModel.isPreviewMode,
                        friends = friends,
                        incomingInvites = incomingInvites,
                        pendingOutgoingInvite = pendingOutgoingInvite,
                        lookupFeedback = lookupFeedback,
                        busy = socialBusy || actionBusy,
                        onSendFriendRequest = socialViewModel::sendFriendRequest,
                        onAcceptFriend = socialViewModel::acceptRequest,
                        onDeclineOrRemoveFriend = socialViewModel::declineOrRemove,
                        onInviteFriend = { friend ->
                            socialViewModel.inviteFriendToGame(
                                friend = friend,
                                existingWaitingRoom = activeWaitingRoom,
                                onRoomReady = { room ->
                                    trackedWaitingRoomId = room.id
                                    selectedTab = 0
                                },
                            )
                        },
                        onCancelOutgoingInvite = socialViewModel::cancelOutgoingInvite,
                        onAcceptInvite = { invite ->
                            socialViewModel.acceptInvite(
                                invite = invite,
                                onEnterMatch = onEnterMatch,
                                onPlayDemoMatch = {},
                                onRequireSignIn = onBack,
                            )
                        },
                        onDeclineInvite = socialViewModel::declineInvite,
                        onClearFeedback = socialViewModel::clearFeedback,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            } else {
                // ROOMS TAB
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Incoming game invites banner visible right inside Rooms too
                    items(incomingInvites, key = { "inv_${it.id}" }) { invite ->
                        IncomingInviteBanner(
                            invite = invite,
                            enabled = !socialBusy && !actionBusy,
                            onAccept = {
                                socialViewModel.acceptInvite(
                                    invite = invite,
                                    onEnterMatch = onEnterMatch,
                                    onPlayDemoMatch = {},
                                    onRequireSignIn = onBack,
                                )
                            },
                            onDecline = { socialViewModel.declineInvite(invite) },
                        )
                    }

                    // Live waiting card when host has created a Private or Waiting Room
                    if (activeWaitingRoom != null) {
                        item(key = "waiting_${activeWaitingRoom.id}") {
                            trackedWaitingRoomId = activeWaitingRoom.id
                            PrivateRoomWaitingCard(
                                room = activeWaitingRoom,
                                onInviteFriendsClick = { selectedTab = 1 },
                                onCancelRoom = {
                                    trackedWaitingRoomId = null
                                    viewModel.cancelWaitingRoom(activeWaitingRoom)
                                },
                            )
                        }
                    }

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

                    // Create Private / Public & Join by Code controls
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RivetedPlankButton(
                                        onClick = {
                                            viewModel.createPrivateRoom { room ->
                                                trackedWaitingRoomId = room.id
                                            }
                                        },
                                        enabled = !actionBusy,
                                        variant = PlankButtonVariant.OAK_BRASS,
                                        testTag = "create_private_room_button",
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = BrassBright, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                "Private Room",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = ParchmentLight,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    BrassEmbossedButton(
                                        onClick = {
                                            viewModel.createMatch { room ->
                                                trackedWaitingRoomId = room.id
                                            }
                                        },
                                        enabled = !actionBusy,
                                        testTag = "create_match_button",
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        if (actionBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = WalnutDeep,
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(5.dp))
                                        Text("Public Table", maxLines = 1)
                                    }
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

                    // Active ongoing matches (resume)
                    val activeMatches = myRooms.filter { it.statusEnum() == MatchStatus.ACTIVE }
                    if (activeMatches.isNotEmpty()) {
                        item {
                            Text(
                                text = "YOUR ACTIVE TABLES",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassBright,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            )
                        }
                        items(activeMatches, key = { "mine_${it.id}" }) { room ->
                            RoomCard(
                                room = room,
                                currentUserId = viewModel.currentUserId,
                                ctaLabel = "Resume",
                                enabled = !actionBusy,
                                onAction = { onEnterMatch(room) },
                            )
                        }
                    }

                    // Open Public Lobbies
                    item {
                        Text(
                            text = "OPEN PUBLIC TABLES",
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
                                                text = "Create a private room above and invite a friend!",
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
}

@Composable
private fun LobbyTabPill(
    label: String,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) FeltEmerald.copy(alpha = 0.9f) else WalnutDeep.copy(alpha = 0.78f)
    val border = if (selected) BrassBright else CedarTrim.copy(alpha = 0.7f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(BorderStroke(if (selected) 1.8.dp else 1.dp, border), RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) BrassBright else ParchmentMid,
        )
        if (badgeCount > 0) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(BrassBright),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = WalnutDeep,
                )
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
