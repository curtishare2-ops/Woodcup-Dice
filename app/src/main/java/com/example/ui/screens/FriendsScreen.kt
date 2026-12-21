package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MatchRoom
import com.example.ui.components.FriendsPanel
import com.example.ui.components.MahoganyParlorBackdrop
import com.example.ui.components.WoodPlankSurface
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.ParchmentMid
import com.example.viewmodel.SocialViewModel

@Composable
fun FriendsScreen(
    viewModel: SocialViewModel,
    onBack: () -> Unit,
    onEnterMatch: (MatchRoom) -> Unit,
    onPlayDemoMatch: (String) -> Unit,
    onOpenMultiplayerLobby: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val invites by viewModel.incomingInvites.collectAsStateWithLifecycle()
    val pendingOutgoingInvite by viewModel.pendingOutgoingInvite.collectAsStateWithLifecycle()
    val feedback by viewModel.lookupFeedback.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    MahoganyParlorBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
                        modifier = Modifier.testTag("friends_back_button"),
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
                            text = "Friends & Codes",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrassBright,
                        )
                        Text(
                            text = if (viewModel.isPreviewMode) {
                                "${viewModel.displayName} • Local Demo Mode"
                            } else {
                                viewModel.displayName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                toast?.let { msg ->
                    WoodPlankSurface(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        borderColor = BrassBright,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }

                FriendsPanel(
                    friendCode = viewModel.friendCode,
                    isPreviewMode = viewModel.isPreviewMode,
                    friends = friends,
                    incomingInvites = invites,
                    pendingOutgoingInvite = pendingOutgoingInvite,
                    lookupFeedback = feedback,
                    busy = busy,
                    onSendFriendRequest = viewModel::sendFriendRequest,
                    onAcceptFriend = viewModel::acceptRequest,
                    onDeclineOrRemoveFriend = viewModel::declineOrRemove,
                    onInviteFriend = { friend ->
                        viewModel.inviteFriendToGame(
                            friend = friend,
                            existingWaitingRoom = null,
                            onRoomReady = {
                                if (!viewModel.isPreviewMode) onOpenMultiplayerLobby()
                            },
                        )
                    },
                    onSimulateAcceptInvite = { outgoing ->
                        viewModel.cancelOutgoingInvite()
                        onPlayDemoMatch(outgoing.friendName)
                    },
                    onCancelOutgoingInvite = viewModel::cancelOutgoingInvite,
                    onAcceptInvite = { invite ->
                        viewModel.acceptInvite(
                            invite = invite,
                            onEnterMatch = onEnterMatch,
                            onPlayDemoMatch = onPlayDemoMatch,
                            onRequireSignIn = onBack,
                        )
                    },
                    onDeclineInvite = viewModel::declineInvite,
                    onClearFeedback = viewModel::clearFeedback,
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
