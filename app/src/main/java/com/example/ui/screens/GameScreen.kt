package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.ScoreCategory
import com.example.game.YahtzeeEngine
import com.example.ui.components.BrassEmbossedButton
import com.example.ui.components.DiceTableWebView
import com.example.ui.components.MiniDieSlot
import com.example.ui.components.PlankButtonVariant
import com.example.ui.components.RivetedPlankButton
import com.example.ui.components.ScorecardLedger
import com.example.ui.components.WoodPlankSurface
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.CrimsonAce
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltEmerald
import com.example.ui.theme.MahoganyElevated
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutDeep

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: MatchUiState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onRollClicked: () -> Unit,
    onToggleHold: (Int) -> Unit,
    onRollAnimationComplete: () -> Unit,
    onSelectCategory: (ScoreCategory) -> Unit,
    onPlayAgain: () -> Unit,
    onConfirmLeave: () -> Unit,
) {
    var showScorecardSheet by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    BackHandler { showLeaveDialog = true }

    val canHold = state.isMyTurn && state.hasRolledThisTurn && state.rollsLeft > 0 && !state.isRollingAnimation && !state.isGameOver
    val canRoll = state.isMyTurn && state.rollsLeft > 0 && !state.isRollingAnimation && !state.isGameOver && !state.isWaitingForOpponent
    val bestPreview = remember(state.diceValues, state.localScorecard, state.hasRolledThisTurn, state.isMyTurn) {
        if (state.isMyTurn && state.hasRolledThisTurn && !state.isGameOver) {
            YahtzeeEngine.computePreviews(state.diceValues, state.localScorecard).values.maxOrNull()
        } else null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WalnutDeep),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Pinned Top Wooden Plank Scoreboard Header (Both Player Names + Live Totals + Turn Glow!)
            TopScoreboardPlank(
                state = state,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onLeaveClick = { showLeaveDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            )

            // 2. Adaptive body: side-by-side on wide tablets, stacked 3D tray + drawer on portrait phones
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 760.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(if (isWide) 1.28f else 1f)
                            .fillMaxHeight(),
                    ) {
                        // Full-bleed 3D Three.js Rolling Tray with status ribbon overlay
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            DiceTableWebView(
                                diceValues = state.diceValues,
                                heldMask = state.heldMask,
                                isMuted = isMuted,
                                isInteractive = canHold || canRoll,
                                highlightCup = canRoll,
                                rollCommandId = state.rollCommandId,
                                rollIsOpponent = state.rollIsOpponent,
                                syncCommandId = state.syncCommandId,
                                syncInstant = state.syncInstant,
                                celebrateCommandId = state.celebrateCommandId,
                                resetCommandId = state.resetCommandId,
                                onDieTapped = onToggleHold,
                                onCupTapped = {
                                    if (canRoll) onRollClicked()
                                },
                                onRollComplete = onRollAnimationComplete,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Status ribbon floating cleanly near the top of the felt tray
                            StatusRibbon(
                                text = state.statusBanner,
                                isMyTurn = state.isMyTurn,
                                roomCode = if (state.isWaitingForOpponent) state.roomCode else "",
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            )

                            // Non-fatal error banner
                            androidx.compose.animation.AnimatedVisibility(
                                visible = state.errorMessage != null,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(12.dp),
                            ) {
                                WoodPlankSurface(
                                    cornerRadius = 12.dp,
                                    borderColor = CrimsonAce,
                                ) {
                                    Text(
                                        text = state.errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFFB4AB),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        // Carved 5-Slot Hold Strip + Embossed Action Controls
                        WoodPlankSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            cornerRadius = 0.dp,
                            borderColor = CedarTrim,
                            borderWidth = 1.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // 5 carved mini die hold slots synced 1:1 with the 3D rail
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    for (i in 0 until 5) {
                                        MiniDieSlot(
                                            value = state.diceValues.getOrElse(i) { 1 },
                                            held = state.heldMask.getOrElse(i) { false },
                                            enabled = canHold,
                                            index = i,
                                            onClick = { onToggleHold(i) },
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                // Action button row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!isWide) {
                                        val promptPickScore = state.isMyTurn && state.hasRolledThisTurn && state.rollsLeft == 0
                                        RivetedPlankButton(
                                            onClick = { showScorecardSheet = true },
                                            variant = if (promptPickScore) PlankButtonVariant.EMERALD_FELT else PlankButtonVariant.WALNUT_CARVED,
                                            testTag = "open_scorecard_button",
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(0.95f),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Assignment,
                                                    contentDescription = null,
                                                    tint = BrassBright,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Column(horizontalAlignment = Alignment.Start) {
                                                    Text(
                                                        text = "Scorecard",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = ParchmentLight,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (bestPreview != null) {
                                                        Text(
                                                            text = "Best +$bestPreview",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = BrassBright,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    RivetedPlankButton(
                                        onClick = onRollClicked,
                                        enabled = canRoll,
                                        variant = PlankButtonVariant.OAK_BRASS,
                                        testTag = "roll_dice_button",
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(if (isWide) 1f else 1.25f),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val labelTint = if (canRoll) ParchmentLight else ParchmentMid.copy(alpha = 0.55f)
                                            Icon(
                                                imageVector = Icons.Rounded.Casino,
                                                contentDescription = null,
                                                tint = if (canRoll) BrassBright else labelTint,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = when {
                                                    state.isWaitingForOpponent -> "Waiting…"
                                                    state.isGameOver -> "Match Over"
                                                    !state.isMyTurn -> "${state.opponentName.take(9)}…"
                                                    state.rollsLeft == 0 -> "Pick Score"
                                                    state.isRollingAnimation -> "Rolling…"
                                                    else -> "ROLL DICE (${state.rollsLeft})"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = labelTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expanded tablet side-by-side scorecard pane
                    if (isWide) {
                        ScorecardLedger(
                            state = state,
                            onSelectCategory = { cat -> onSelectCategory(cat) },
                            modifier = Modifier
                                .weight(0.88f)
                                .fillMaxHeight()
                                .padding(top = 6.dp, end = 6.dp)
                                .navigationBarsPadding(),
                        )
                    }
                }
            }
        }

        // Slide-up Parchment Scorecard Drawer (compact portrait phones)
        if (showScorecardSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showScorecardSheet = false },
                sheetState = sheetState,
                containerColor = Color.Transparent,
                dragHandle = null,
            ) {
                ScorecardLedger(
                    state = state,
                    onSelectCategory = { cat ->
                        onSelectCategory(cat)
                        showScorecardSheet = false
                    },
                    onClose = { showScorecardSheet = false },
                )
            }
        }

        // Game Over / Abandoned Plaque Overlay
        if (state.isGameOver || state.isAbandoned) {
            MatchEndOverlay(
                state = state,
                onPlayAgain = onPlayAgain,
                onReturnToLobby = onConfirmLeave,
            )
        }

        // Stitched Parchment / Wood Leave Match Confirmation Modal
        if (showLeaveDialog) {
            LeaveMatchConfirmationModal(
                onStay = { showLeaveDialog = false },
                onLeave = {
                    showLeaveDialog = false
                    onConfirmLeave()
                },
            )
        }
    }
}

@Composable
private fun TopScoreboardPlank(
    state: MatchUiState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLeaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WoodPlankSurface(
        modifier = modifier,
        cornerRadius = 0.dp,
        borderColor = BrassPrimary.copy(alpha = 0.72f),
        borderWidth = 1.dp,
        showRivets = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Carved wooden Leave Game exit tag with subtle brass trim (>= 48dp touch height via padding)
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp, end = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF4F2D1A), WalnutDeep)))
                        .border(BorderStroke(1.2.dp, BrassPrimary.copy(alpha = 0.85f)), RoundedCornerShape(10.dp))
                        .testTag("leave_match_button")
                        .clickable(onClick = onLeaveClick)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = "Leave Game",
                            tint = BrassBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Leave",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ParchmentLight,
                            maxLines = 1,
                        )
                    }
                }

                // Local Player Carved Nameplate
                PlayerScoreBadge(
                    name = state.localName,
                    score = state.localScorecard.grandTotal,
                    isActive = state.isMyTurn && !state.isGameOver && !state.isAbandoned,
                    modifier = Modifier.weight(1f),
                )

                // Center carved round medallion
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WalnutDeep)
                            .border(1.dp, BrassPrimary.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "R${state.roundNumber}/13",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassBright,
                            maxLines = 1,
                        )
                    }
                }

                // Opponent / Bot 1 Carved Nameplate
                PlayerScoreBadge(
                    name = state.opponentName,
                    score = state.opponentScorecard.grandTotal,
                    isActive = !state.isMyTurn && !state.isGameOver && !state.isAbandoned && !state.isWaitingForOpponent,
                    modifier = Modifier.weight(1f),
                )

                // Mute/Unmute audio toggle (>= 48dp touch target)
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("game_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                        tint = BrassBright,
                    )
                }
            }
            // Fine brass inlaid rule along bottom of nameplate
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(BrassDeep.copy(alpha = 0.35f), BrassBright.copy(alpha = 0.85f), BrassDeep.copy(alpha = 0.35f))
                        )
                    ),
            )
        }
    }
}

@Composable
private fun PlayerScoreBadge(
    name: String,
    score: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "turnPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) BrassBright else CedarTrim.copy(alpha = 0.55f),
        animationSpec = tween(250),
        label = "turnBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) FeltEmerald.copy(alpha = 0.9f) else WalnutDark.copy(alpha = 0.78f),
        animationSpec = tween(250),
        label = "turnBg",
    )

    val effectiveBorder = if (isActive) borderColor.copy(alpha = pulseAlpha) else borderColor

    Row(
        modifier = modifier
            .shadow(
                elevation = if (isActive) 10.dp else 2.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = if (isActive) BrassBright else Color.Black,
                spotColor = if (isActive) BrassBright else Color.Black,
            )
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(BorderStroke(if (isActive) 2.dp else 1.dp, effectiveBorder), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(BrassBright.copy(alpha = pulseAlpha)),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) ParchmentLight else ParchmentMid.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isActive) BrassBright else ParchmentLight,
        )
    }
}

@Composable
private fun StatusRibbon(
    text: String,
    isMyTurn: Boolean,
    roomCode: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        if (isMyTurn) listOf(WalnutDeep.copy(alpha = 0.86f), FeltDeep.copy(alpha = 0.90f))
                        else listOf(WalnutDeep.copy(alpha = 0.88f), MahoganyElevated.copy(alpha = 0.90f))
                    )
                )
                .border(
                    BorderStroke(1.dp, if (isMyTurn) BrassPrimary.copy(alpha = 0.78f) else CedarTrim),
                    RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isMyTurn) BrassBright else ParchmentLight,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (roomCode.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrassPrimary)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "ROOM CODE: $roomCode",
                    style = MaterialTheme.typography.labelMedium,
                    color = WalnutDeep,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}

@Composable
private fun MatchEndOverlay(
    state: MatchUiState,
    onPlayAgain: () -> Unit,
    onReturnToLobby: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        WoodPlankSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            borderColor = BrassBright,
            borderWidth = 2.dp,
            elevated = true,
            showRivets = true,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = BrassBright,
                    modifier = Modifier.size(54.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (state.isAbandoned) "Match Ended" else state.winnerLabel,
                    style = MaterialTheme.typography.displayMedium,
                    color = BrassBright,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentMid,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WalnutDeep.copy(alpha = 0.72f))
                        .border(1.dp, CedarTrim, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.localName, style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
                        Text(
                            state.localScorecard.grandTotal.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = BrassBright,
                        )
                        if (state.localScorecard.upperBonus > 0) {
                            Text("Includes +35 bonus", style = MaterialTheme.typography.labelSmall, color = ParchmentMid.copy(alpha = 0.75f))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.opponentName, style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
                        Text(
                            state.opponentScorecard.grandTotal.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = ParchmentLight,
                        )
                        if (state.opponentScorecard.upperBonus > 0) {
                            Text("Includes +35 bonus", style = MaterialTheme.typography.labelSmall, color = ParchmentMid.copy(alpha = 0.75f))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (state.mode == GameMode.OFFLINE_BOT) {
                    RivetedPlankButton(
                        onClick = onPlayAgain,
                        variant = PlankButtonVariant.OAK_BRASS,
                        testTag = "play_again_button",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BrassBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Play Again", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ParchmentLight)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                RivetedPlankButton(
                    onClick = onReturnToLobby,
                    variant = PlankButtonVariant.WALNUT_CARVED,
                    testTag = "return_to_lobby_button",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Return to Lobby", style = MaterialTheme.typography.labelLarge, color = ParchmentLight)
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveMatchConfirmationModal(
    onStay: () -> Unit,
    onLeave: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onStay)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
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
                .padding(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Leave current match?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = SepiaInk,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Your progress in this game will be lost.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SepiaInk.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RivetedPlankButton(
                        onClick = onStay,
                        variant = PlankButtonVariant.EMERALD_FELT,
                        testTag = "cancel_leave_button",
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Stay in Game",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentLight,
                                maxLines = 1,
                            )
                        }
                    }
                    RivetedPlankButton(
                        onClick = onLeave,
                        variant = PlankButtonVariant.OAK_BRASS,
                        testTag = "confirm_leave_button",
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Leave Match",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentLight,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
