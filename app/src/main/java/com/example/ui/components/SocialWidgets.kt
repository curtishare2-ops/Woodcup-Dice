package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FriendEntry
import com.example.data.FriendLookupFeedback
import com.example.data.FriendPresence
import com.example.data.FriendshipStatus
import com.example.data.GameInvite
import com.example.data.MatchRoom
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.CrimsonAce
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltEmerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutDeep
import kotlinx.coroutines.delay

/**
 * Carved wooden incoming game invite toast/card with Accept & Decline actions.
 */
@Composable
fun IncomingInviteBanner(
    invite: GameInvite,
    enabled: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WoodPlankSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("incoming_invite_banner_${invite.roomCode}"),
        cornerRadius = 16.dp,
        borderColor = BrassBright,
        borderWidth = 2.dp,
        elevated = true,
        showRivets = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FeltEmerald.copy(alpha = 0.85f))
                        .border(1.5.dp, BrassBright, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MailOutline,
                        contentDescription = null,
                        tint = BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GAME INVITE",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassBright,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "${invite.fromName} invited you to play",
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(WalnutDeep)
                        .border(1.dp, BrassPrimary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = invite.roomCode,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrassBright,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RivetedPlankButton(
                    onClick = onDecline,
                    enabled = enabled,
                    variant = PlankButtonVariant.WALNUT_CARVED,
                    testTag = "decline_invite_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = ParchmentMid, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Decline", style = MaterialTheme.typography.labelLarge, color = ParchmentLight)
                    }
                }
                RivetedPlankButton(
                    onClick = onAccept,
                    enabled = enabled,
                    variant = PlankButtonVariant.EMERALD_FELT,
                    testTag = "accept_invite_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = BrassBright, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Accept", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ParchmentLight)
                    }
                }
            }
        }
    }
}

/**
 * Handcrafted wooden waiting room card shown to the host after creating a Private Room.
 * Features the shareable Room Code with one-tap Copy Code, host seat, and empty opponent slot.
 */
@Composable
fun PrivateRoomWaitingCard(
    room: MatchRoom,
    onInviteFriendsClick: () -> Unit,
    onCancelRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    WoodPlankSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("private_room_waiting_card"),
        cornerRadius = 18.dp,
        borderColor = BrassBright,
        borderWidth = 1.8.dp,
        elevated = true,
        showRivets = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (room.openLobby) "WAITING ROOM" else "PRIVATE ROOM",
                style = MaterialTheme.typography.labelSmall,
                color = BrassBright,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(6.dp))

            // Room Code medallion + Copy button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(WalnutDeep)
                        .border(1.5.dp, BrassPrimary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = room.roomCode,
                        fontFamily = JetBrainsMono,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = BrassBright,
                    )
                }
                CarvedWoodButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(room.roomCode))
                        copied = true
                    },
                    borderColor = BrassPrimary,
                    testTag = "copy_room_code_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy room code",
                        tint = BrassBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(if (copied) "Copied!" else "Copy Code", maxLines = 1)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Two-seat wooden nameplate strip: Host vs. Empty Opponent Slot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Host Seat
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FeltDeep.copy(alpha = 0.85f))
                        .border(1.5.dp, BrassPrimary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(BrassBright),
                    )
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("HOST", style = MaterialTheme.typography.labelSmall, color = BrassBright, fontSize = 9.sp)
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.labelLarge,
                            color = ParchmentLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Empty Opponent Slot (dashed brass border)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WalnutDeep.copy(alpha = 0.65f))
                        .drawBehind {
                            drawRoundRect(
                                color = BrassPrimary.copy(alpha = 0.58f),
                                cornerRadius = CornerRadius(12.dp.toPx()),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                ),
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = BrassBright.copy(alpha = 0.8f),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("OPPONENT", style = MaterialTheme.typography.labelSmall, color = ParchmentMid.copy(alpha = 0.65f), fontSize = 9.sp)
                            Text(
                                text = "Waiting…",
                                style = MaterialTheme.typography.labelLarge,
                                color = ParchmentMid.copy(alpha = 0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RivetedPlankButton(
                    onClick = onInviteFriendsClick,
                    variant = PlankButtonVariant.EMERALD_FELT,
                    testTag = "waiting_invite_friend_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = BrassBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Invite Friend", style = MaterialTheme.typography.labelLarge, color = ParchmentLight)
                    }
                }
                TextButton(
                    onClick = onCancelRoom,
                    modifier = Modifier.testTag("cancel_private_room_button"),
                ) {
                    Text("Cancel", color = Color(0xFFFFB4AB))
                }
            }
        }
    }
}

/**
 * Reusable Friends panel featuring shareable Friend Code, Add Friend search & feedback states,
 * Pending requests, Online/In-Game/Offline status dots, and quick Invite to Game buttons.
 */
@Composable
fun FriendsPanel(
    friendCode: String,
    isPreviewMode: Boolean,
    friends: List<FriendEntry>,
    incomingInvites: List<GameInvite>,
    lookupFeedback: FriendLookupFeedback?,
    busy: Boolean,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriend: (FriendEntry) -> Unit,
    onDeclineOrRemoveFriend: (FriendEntry) -> Unit,
    onInviteFriend: (FriendEntry) -> Unit,
    onAcceptInvite: (GameInvite) -> Unit,
    onDeclineInvite: (GameInvite) -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var codeCopied by remember { mutableStateOf(false) }

    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(1800L)
            codeCopied = false
        }
    }

    val incomingRequests = friends.filter { it.isIncomingRequest }
    val pendingOutgoing = friends.filter { it.status == FriendshipStatus.PENDING && !it.isIncomingRequest }
    val acceptedFriends = friends.filter { it.status == FriendshipStatus.ACCEPTED }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isPreviewMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WalnutDeep.copy(alpha = 0.85f))
                    .border(1.dp, BrassPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Preview Mode • Try adding WD-8842 (Elena) or sign in with Google for live friends & invites.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassBright,
                )
            }
        }

        // Incoming game invite banners
        incomingInvites.forEach { invite ->
            IncomingInviteBanner(
                invite = invite,
                enabled = !busy,
                onAccept = { onAcceptInvite(invite) },
                onDecline = { onDeclineInvite(invite) },
            )
        }

        // Shareable Friend Code Nameplate
        WoodPlankSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            borderColor = BrassPrimary,
            showRivets = true,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YOUR FRIEND CODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassBright,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = friendCode,
                        fontFamily = JetBrainsMono,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentLight,
                        letterSpacing = 2.sp,
                        modifier = Modifier.testTag("my_friend_code_text"),
                    )
                }
                CarvedWoodButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(friendCode))
                        codeCopied = true
                    },
                    borderColor = BrassPrimary,
                    testTag = "copy_friend_code_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (codeCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy friend code",
                        tint = BrassBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(if (codeCopied) "Copied!" else "Copy")
                }
            }
        }

        // Add Friend Input + Feedback Pill
        WoodPlankSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            borderColor = CedarTrim,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                Text(
                    text = "ADD A FRIEND",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassBright,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it.take(64)
                            if (lookupFeedback != null) onClearFeedback()
                        },
                        placeholder = { Text("WD-4821, email, or name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrassPrimary,
                            unfocusedBorderColor = CedarTrim,
                            focusedTextColor = ParchmentLight,
                            unfocusedTextColor = ParchmentLight,
                            cursorColor = BrassBright,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_friend_input"),
                    )
                    RivetedPlankButton(
                        onClick = { onSendFriendRequest(query) },
                        enabled = !busy && query.isNotBlank(),
                        variant = PlankButtonVariant.OAK_BRASS,
                        testTag = "add_friend_button",
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = "Send friend request",
                            tint = ParchmentLight,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge, color = ParchmentLight, fontWeight = FontWeight.Bold)
                    }
                }

                lookupFeedback?.let { fb ->
                    Spacer(Modifier.height(8.dp))
                    val (label, bgCol, textCol) = when (fb) {
                        is FriendLookupFeedback.RequestSent -> Triple(
                            "Request Sent to ${fb.displayName} (${fb.friendCode})",
                            FeltEmerald.copy(alpha = 0.65f),
                            ParchmentLight,
                        )
                        is FriendLookupFeedback.Pending -> Triple(
                            "Pending • Request already open with ${fb.displayName}",
                            Color(0xFF6B4E1A),
                            BrassBright,
                        )
                        is FriendLookupFeedback.Accepted -> Triple(
                            "Accepted • You and ${fb.displayName} are friends!",
                            FeltEmerald.copy(alpha = 0.85f),
                            BrassBright,
                        )
                        is FriendLookupFeedback.NotFound -> Triple(
                            "Not Found • No player matches \"${fb.query}\"",
                            CrimsonAce.copy(alpha = 0.35f),
                            Color(0xFFFFB4AB),
                        )
                        is FriendLookupFeedback.Error -> Triple(
                            fb.message,
                            CrimsonAce.copy(alpha = 0.35f),
                            Color(0xFFFFB4AB),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgCol)
                            .border(1.dp, textCol.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("add_friend_feedback"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = textCol)
                    }
                }
            }
        }

        // Incoming Friend Requests
        if (incomingRequests.isNotEmpty()) {
            Text(
                text = "FRIEND REQUESTS (${incomingRequests.size})",
                style = MaterialTheme.typography.labelSmall,
                color = BrassBright,
                modifier = Modifier.padding(start = 4.dp),
            )
            incomingRequests.forEach { req ->
                WoodPlankSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    borderColor = BrassPrimary,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.displayName, style = MaterialTheme.typography.titleSmall, color = ParchmentLight)
                            Text(req.friendCode, fontFamily = JetBrainsMono, fontSize = 11.sp, color = BrassBright)
                        }
                        TextButton(
                            onClick = { onDeclineOrRemoveFriend(req) },
                            modifier = Modifier.testTag("decline_friend_${req.friendCode}"),
                        ) {
                            Text("Decline", color = ParchmentMid)
                        }
                        CarvedWoodButton(
                            onClick = { onAcceptFriend(req) },
                            enabled = !busy,
                            borderColor = BrassBright,
                            testTag = "accept_friend_${req.friendCode}",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("Accept", color = BrassBright)
                        }
                    }
                }
            }
        }

        // Accepted Friends List
        Text(
            text = "FRIENDS (${acceptedFriends.size})",
            style = MaterialTheme.typography.labelSmall,
            color = BrassBright,
            modifier = Modifier.padding(start = 4.dp),
        )
        if (acceptedFriends.isEmpty()) {
            WoodPlankSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = BrassPrimary.copy(alpha = 0.7f),
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("No friends added yet", style = MaterialTheme.typography.titleSmall, color = ParchmentLight)
                    Text(
                        "Share your code $friendCode or add a friend above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMid.copy(alpha = 0.8f),
                    )
                }
            }
        } else {
            acceptedFriends.forEach { friend ->
                FriendRowCard(
                    friend = friend,
                    enabled = !busy,
                    onInvite = { onInviteFriend(friend) },
                )
            }
        }

        // Outgoing Pending Requests
        if (pendingOutgoing.isNotEmpty()) {
            Text(
                text = "PENDING (${pendingOutgoing.size})",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentMid.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 4.dp),
            )
            pendingOutgoing.forEach { pending ->
                WoodPlankSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp,
                    borderColor = CedarTrim,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pending.displayName, style = MaterialTheme.typography.titleSmall, color = ParchmentLight)
                            Text(
                                "${pending.friendCode} • Pending acceptance",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassBright.copy(alpha = 0.82f),
                            )
                        }
                        TextButton(onClick = { onDeclineOrRemoveFriend(pending) }) {
                            Text("Cancel", color = ParchmentMid.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRowCard(
    friend: FriendEntry,
    enabled: Boolean,
    onInvite: () -> Unit,
) {
    val dotColor = when (friend.presence) {
        FriendPresence.ONLINE -> Color(0xFF4ADE80)
        FriendPresence.IN_GAME -> BrassBright
        FriendPresence.OFFLINE -> Color(0xFF8C7E70)
    }
    val canInvite = friend.presence == FriendPresence.ONLINE

    WoodPlankSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_row_${friend.friendCode}"),
        cornerRadius = 14.dp,
        borderColor = if (canInvite) BrassDeep else CedarTrim.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF4B2B18), WalnutDeep)))
                    .border(BorderStroke(1.2.dp, BrassPrimary.copy(alpha = 0.7f)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = friend.displayName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassBright,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friend.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${friend.presence.label} • ${friend.friendCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMid.copy(alpha = 0.85f),
                    )
                }
            }
            if (canInvite) {
                CarvedWoodButton(
                    onClick = onInvite,
                    enabled = enabled,
                    borderColor = BrassBright,
                    testTag = "invite_friend_${friend.friendCode}",
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = BrassBright,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Invite to Game", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = friend.presence.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMid.copy(alpha = 0.65f),
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}
