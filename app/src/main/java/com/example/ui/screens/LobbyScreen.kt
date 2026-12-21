package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.BrassEmbossedButton
import com.example.ui.components.MahoganyParlorBackdrop
import com.example.ui.components.PlankButtonVariant
import com.example.ui.components.RivetedPlankButton
import com.example.ui.components.WoodPlankSurface
import com.example.ui.components.WoodcupEmblem
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.CrimsonAce
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.ParchmentRule
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.RimShadow
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.SepiaMuted
import com.example.ui.theme.WalnutDeep
import com.google.firebase.auth.FirebaseUser

@Composable
fun LobbyScreen(
    guestName: String,
    isMuted: Boolean,
    currentUser: FirebaseUser?,
    onGuestNameChange: (String) -> Unit,
    onToggleMute: () -> Unit,
    onPlayVsBot: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenMultiplayerLobby: () -> Unit,
    onSignOut: () -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showRulesOverlay by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val activeDisplayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: guestName

    MahoganyParlorBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top corner bar: Compact Brass Profile Badge + Mute Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Compact brass-framed player profile badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF3E2416), WalnutDeep)))
                            .border(BorderStroke(1.5.dp, BrassPrimary.copy(alpha = 0.85f)), RoundedCornerShape(24.dp))
                            .testTag("profile_badge_button")
                            .clickable {
                                if (currentUser == null) showEditNameDialog = true
                            }
                            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = BrassBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = activeDisplayName.take(18),
                            style = MaterialTheme.typography.titleSmall,
                            color = ParchmentLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (currentUser == null) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit player name",
                                tint = BrassBright.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    // Mute audio toggle (>= 48dp touch target)
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .testTag("lobby_mute_button")
                            .clip(CircleShape)
                            .background(MahoganySurface.copy(alpha = 0.90f))
                            .border(1.5.dp, BrassPrimary.copy(alpha = 0.72f), CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                            tint = BrassBright,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Custom Woodcup Emblem (leather dice cup + two tilted ivory dice)
                WoodcupEmblem(
                    modifier = Modifier.size(width = 148.dp, height = 132.dp),
                )

                // Carved / Wood-Burned Title Treatment with warm gold/brass trim
                Text(
                    text = "WOODCUP",
                    style = TextStyle(
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        letterSpacing = 3.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFEAB4), BrassPrimary, Color(0xFFA27328)),
                        ),
                        shadow = Shadow(
                            color = RimShadow,
                            offset = Offset(0f, 5f),
                            blurRadius = 6f,
                        ),
                    ),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "DICE",
                    style = TextStyle(
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 8.sp,
                        color = ParchmentLight,
                        shadow = Shadow(
                            color = RimShadow,
                            offset = Offset(0f, 4f),
                            blurRadius = 5f,
                        ),
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                // Engraved brass rule divider with center diamond
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 260.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, BrassPrimary))),
                    )
                    Text(
                        text = "  ◆  ",
                        color = BrassBright,
                        fontSize = 11.sp,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(BrassPrimary, Color.Transparent))),
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Handcrafted Parlor Tabletop Classic",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentMid.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(20.dp))

                // Three Riveted Beveled Wooden Plank Action Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. Play vs. Bot (Offline)
                    RivetedPlankButton(
                        onClick = onPlayVsBot,
                        variant = PlankButtonVariant.OAK_BRASS,
                        testTag = "play_vs_bot_button",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = ParchmentLight,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Play vs. Bot (Offline)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF6E4),
                                )
                                Text(
                                    text = "Instant match • Animated AI opponent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF3DEC0).copy(alpha = 0.88f),
                                )
                            }
                        }
                    }

                    // 2. Multiplayer (Sign in with Google / Open Lobbies)
                    RivetedPlankButton(
                        onClick = {
                            if (currentUser != null) {
                                onOpenMultiplayerLobby()
                            } else {
                                authError = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    },
                                )
                            }
                        },
                        enabled = !isSigningIn,
                        variant = PlankButtonVariant.EMERALD_FELT,
                        testTag = if (currentUser == null) "google_sign_in_button" else "open_multiplayer_lobby_button",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = BrassBright,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = BrassBright,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = if (currentUser == null) {
                                        if (isSigningIn) "Signing in…" else "Multiplayer (Sign in with Google)"
                                    } else {
                                        "Multiplayer Lobbies"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ParchmentLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (currentUser == null) {
                                        "Create or join live 2-player rooms"
                                    } else {
                                        "Playing as ${currentUser.displayName ?: "Player"}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentMid.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    // 3. Friends & Codes (prominent brass-framed wooden button)
                    RivetedPlankButton(
                        onClick = onOpenFriends,
                        variant = PlankButtonVariant.OAK_BRASS,
                        testTag = "open_friends_button",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = BrassBright,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Friends & Codes",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF6E4),
                                )
                                Text(
                                    text = "Your code • Add Friend • Invite to game",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF3DEC0).copy(alpha = 0.9f),
                                )
                            }
                        }
                    }

                    // 4. How to Play / Rules
                    RivetedPlankButton(
                        onClick = { showRulesOverlay = true },
                        variant = PlankButtonVariant.WALNUT_CARVED,
                        testTag = "how_to_play_button",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = BrassBright,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "How to Play / Rules",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ParchmentLight,
                            )
                        }
                    }
                }

                authError?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFFB4AB),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 420.dp),
                    )
                }

                if (currentUser != null) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Text("Sign out of Google account", color = BrassBright.copy(alpha = 0.88f))
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

            // Crisp Linen / Parchment Rules Card Overlay
            if (showRulesOverlay) {
                RulesParchmentOverlay(onDismiss = { showRulesOverlay = false })
            }

            // Editable Guest Name Dialog
            if (showEditNameDialog) {
                var draft by remember(guestName) { mutableStateOf(guestName) }
                AlertDialog(
                    onDismissRequest = { showEditNameDialog = false },
                    containerColor = MahoganySurface,
                    titleContentColor = BrassBright,
                    textContentColor = ParchmentLight,
                    title = { Text("Your Table Name", style = MaterialTheme.typography.titleLarge) },
                    text = {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it.take(24) },
                            singleLine = true,
                            label = { Text("Display Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrassPrimary,
                                unfocusedBorderColor = CedarTrim,
                                focusedLabelColor = BrassBright,
                                unfocusedLabelColor = ParchmentMid.copy(alpha = 0.8f),
                                focusedTextColor = ParchmentLight,
                                unfocusedTextColor = ParchmentLight,
                                cursorColor = BrassBright,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_name_input"),
                        )
                    },
                    confirmButton = {
                        BrassEmbossedButton(
                            onClick = {
                                onGuestNameChange(draft.trim().ifBlank { "Player" })
                                showEditNameDialog = false
                            },
                            testTag = "save_guest_name_button",
                        ) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditNameDialog = false }) {
                            Text("Cancel", color = BrassBright)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RulesParchmentOverlay(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(ParchmentLight, ParchmentMid)))
                .border(BorderStroke(3.dp, CedarTrim), RoundedCornerShape(18.dp))
                .drawBehind {
                    val inset = 8.dp.toPx()
                    drawRoundRect(
                        color = BrassDeep.copy(alpha = 0.55f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                    )
                }
                .clickable(enabled = false) {}
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Woodcup Dice Rules",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SepiaInk,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_rules_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close rules", tint = SepiaInk)
                    }
                }
                HorizontalDivider(thickness = 1.5.dp, color = BrassDeep.copy(alpha = 0.6f))
                Spacer(Modifier.height(10.dp))

                RuleLine("13 Rounds", "Each player fills all 13 scorecard rows once.")
                RuleLine("3 Rolls per Turn", "Tap the Roll button or the leather cup directly to tumble the dice.")
                RuleLine("Hold & Release", "Tap any 3D die or its carved slot below the tray to lock it on the front rail.")
                RuleLine("Upper Bonus (+35)", "Score 63+ across Ones through Sixes to earn a +35 bonus.")
                RuleLine("Woodcup Five", "Five of a kind scores 50! Roll additional ones for +100 bonus points each.")
                RuleLine("Live Previews", "After rolling, open your clipboard scorecard to see muted score previews.")

                Spacer(Modifier.height(14.dp))
                BrassEmbossedButton(
                    onClick = onDismiss,
                    testTag = "rules_got_it_button",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Back to Table", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RuleLine(title: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = CrimsonAce,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = SepiaInk.copy(alpha = 0.9f),
        )
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = ParchmentRule.copy(alpha = 0.55f))
    }
}
