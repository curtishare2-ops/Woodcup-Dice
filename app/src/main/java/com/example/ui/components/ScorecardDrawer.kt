package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.MatchUiState
import com.example.game.ScoreCategory
import com.example.game.YahtzeeEngine
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.CrimsonAce
import com.example.ui.theme.FeltEmerald
import com.example.ui.theme.ParchmentHighlight
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.ParchmentRule
import com.example.ui.theme.RimShadow
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.SepiaMuted
import com.example.ui.theme.SuccessSage
import com.example.ui.theme.WalnutDeep

/**
 * Stitched cream-parchment ledger sheet clipped onto a dark walnut wooden clipboard
 * with a sculpted antique brass clip at the top edge.
 */
@Composable
fun ScorecardLedger(
    state: MatchUiState,
    onSelectCategory: (ScoreCategory) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val canPick = state.isMyTurn && state.hasRolledThisTurn && !state.isRollingAnimation && !state.isGameOver
    val previews = if (canPick) {
        YahtzeeEngine.computePreviews(state.diceValues, state.localScorecard)
    } else {
        emptyMap()
    }
    val bonusReady = YahtzeeEngine.qualifiesForFiveBonus(state.diceValues, state.localScorecard) && canPick

    // Outer dark walnut clipboard backing
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), ambientColor = RimShadow)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4F2E1B), Color(0xFF2B180E))))
            .border(
                BorderStroke(2.dp, BrassDeep),
                RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            )
            .padding(top = 12.dp, start = 8.dp, end = 8.dp, bottom = 10.dp),
    ) {
        // Stitched cream parchment ledger sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFAF2E3), ParchmentMid)))
                .drawBehind {
                    val inset = 5.dp.toPx()
                    drawRoundRect(
                        color = BrassDeep.copy(alpha = 0.42f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f),
                        ),
                    )
                }
                .border(BorderStroke(1.2.dp, CedarTrim.copy(alpha = 0.7f)), RoundedCornerShape(14.dp))
                .padding(bottom = 12.dp),
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Woodcup Dice Scorecard",
                        style = MaterialTheme.typography.titleLarge,
                        color = SepiaInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            bonusReady -> "Woodcup Five Bonus active (+100)!"
                            canPick -> "Tap an open row to lock your score"
                            !state.isMyTurn -> "Waiting for ${state.opponentName}…"
                            else -> "Roll dice to reveal live previews"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bonusReady) CrimsonAce else SepiaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_scorecard_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close scorecard",
                            tint = SepiaInk,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                HorizontalDivider(thickness = 1.5.dp, color = BrassDeep.copy(alpha = 0.65f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SepiaMuted,
                        modifier = Modifier.weight(1.7f),
                    )
                    Text(
                        text = state.localName.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isMyTurn) FeltEmerald else SepiaInk,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.75f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.opponentName.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!state.isMyTurn && !state.isGameOver) CrimsonAce else SepiaMuted,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.75f),
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ParchmentRule)

                SectionBand(title = "UPPER SECTION")
                ScoreCategory.upperCategories.forEach { cat ->
                    ScoreRow(
                        category = cat,
                        localScore = state.localScorecard.scores[cat],
                        opponentScore = state.opponentScorecard.scores[cat],
                        previewScore = previews[cat],
                        canPick = canPick && !state.localScorecard.scores.containsKey(cat),
                        isLastLocal = state.lastScoredCategory == cat && state.lastScoredByLocal == true,
                        isLastOpponent = state.lastScoredCategory == cat && state.lastScoredByLocal == false,
                        onClick = { onSelectCategory(cat) },
                    )
                    HorizontalDivider(color = ParchmentRule.copy(alpha = 0.65f))
                }

                UpperBonusBar(
                    localSubtotal = state.localScorecard.upperSubtotal,
                    localBonus = state.localScorecard.upperBonus,
                    opponentSubtotal = state.opponentScorecard.upperSubtotal,
                    opponentBonus = state.opponentScorecard.upperBonus,
                )

                Spacer(Modifier.height(6.dp))
                SectionBand(title = "LOWER SECTION")
                ScoreCategory.lowerCategories.forEach { cat ->
                    ScoreRow(
                        category = cat,
                        localScore = state.localScorecard.scores[cat],
                        opponentScore = state.opponentScorecard.scores[cat],
                        previewScore = previews[cat],
                        canPick = canPick && !state.localScorecard.scores.containsKey(cat),
                        isLastLocal = state.lastScoredCategory == cat && state.lastScoredByLocal == true,
                        isLastOpponent = state.lastScoredCategory == cat && state.lastScoredByLocal == false,
                        onClick = { onSelectCategory(cat) },
                    )
                    HorizontalDivider(color = ParchmentRule.copy(alpha = 0.65f))
                }

                if (state.localScorecard.fiveBonusCount > 0 || state.opponentScorecard.fiveBonusCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BrassPrimary.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = BrassDeep,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text(
                            text = "Five Bonus (+100 ea)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = SepiaInk,
                            modifier = Modifier.weight(1.6f),
                        )
                        Text(
                            text = "+${state.localScorecard.woodenFiveBonusPoints}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SuccessSage,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.75f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "+${state.opponentScorecard.woodenFiveBonusPoints}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SepiaMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.75f),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(WalnutDeep, Color(0xFF3E2618))))
                        .border(BorderStroke(1.5.dp, BrassPrimary), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "GRAND TOTAL",
                        style = MaterialTheme.typography.titleSmall,
                        color = BrassBright,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.weight(1.6f),
                    )
                    Text(
                        text = state.localScorecard.grandTotal.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentLight,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.opponentScorecard.grandTotal.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentMid.copy(alpha = 0.85f),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f),
                    )
                }
            }
        }

        // Sculpted antique brass clipboard clamp centered at top edge
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(108.dp)
                .height(24.dp)
                .shadow(6.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.verticalGradient(listOf(BrassBright, BrassPrimary, BrassDeep)))
                .border(1.dp, RimShadow.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(WalnutDeep.copy(alpha = 0.72f)),
            )
        }
    }
}

@Composable
private fun SectionBand(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(CedarTrim.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = SepiaInk.copy(alpha = 0.8f),
            letterSpacing = 0.9.sp,
        )
    }
}

@Composable
private fun UpperBonusBar(
    localSubtotal: Int,
    localBonus: Int,
    opponentSubtotal: Int,
    opponentBonus: Int,
) {
    val progress = (localSubtotal / 63f).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ParchmentHighlight.copy(alpha = 0.45f))
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Upper Bonus (+35 at 63)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SepiaInk,
                modifier = Modifier.weight(1.7f),
            )
            Text(
                text = if (localBonus > 0) "$localSubtotal (+35)" else "$localSubtotal/63",
                style = MaterialTheme.typography.labelMedium,
                color = if (localBonus > 0) SuccessSage else SepiaInk,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.75f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (opponentBonus > 0) "$opponentSubtotal (+35)" else "$opponentSubtotal/63",
                style = MaterialTheme.typography.labelMedium,
                color = if (opponentBonus > 0) SuccessSage else SepiaMuted,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.75f),
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (localBonus > 0) SuccessSage else BrassDeep,
            trackColor = ParchmentRule,
        )
    }
}

@Composable
private fun ScoreRow(
    category: ScoreCategory,
    localScore: Int?,
    opponentScore: Int?,
    previewScore: Int?,
    canPick: Boolean,
    isLastLocal: Boolean,
    isLastOpponent: Boolean,
    onClick: () -> Unit,
) {
    val rowBg = when {
        isLastLocal -> SuccessSage.copy(alpha = 0.16f)
        isLastOpponent -> CrimsonAce.copy(alpha = 0.12f)
        canPick && previewScore != null && previewScore > 0 -> BrassPrimary.copy(alpha = 0.14f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("score_row_${category.name.lowercase()}")
            .background(rowBg)
            .clickable(enabled = canPick, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1.7f)) {
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (localScore == null && canPick) FontWeight.Bold else FontWeight.SemiBold,
                color = if (localScore != null) SepiaInk.copy(alpha = 0.85f) else SepiaInk,
            )
            Text(
                text = category.shortHint,
                style = MaterialTheme.typography.labelSmall,
                color = SepiaMuted,
                maxLines = 1,
            )
        }

        val localText = when {
            localScore != null -> localScore.toString()
            previewScore != null -> previewScore.toString()
            else -> "—"
        }
        val localColor = when {
            localScore != null -> SepiaInk
            previewScore != null && previewScore > 0 -> SuccessSage
            previewScore != null -> SepiaMuted.copy(alpha = 0.72f)
            else -> SepiaMuted.copy(alpha = 0.35f)
        }
        Box(
            modifier = Modifier
                .weight(0.75f)
                .let {
                    if (localScore == null && canPick) {
                        it
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if ((previewScore ?: 0) > 0) SuccessSage.copy(alpha = 0.12f)
                                else ParchmentRule.copy(alpha = 0.35f)
                            )
                            .border(
                                1.dp,
                                if ((previewScore ?: 0) > 0) SuccessSage.copy(alpha = 0.5f)
                                else ParchmentRule,
                                RoundedCornerShape(8.dp),
                            )
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    } else it.padding(horizontal = 6.dp, vertical = 5.dp)
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = localText,
                style = MaterialTheme.typography.labelMedium,
                fontStyle = if (localScore == null && previewScore != null) FontStyle.Italic else FontStyle.Normal,
                fontWeight = if (localScore != null || (previewScore ?: 0) > 0) FontWeight.Bold else FontWeight.Normal,
                color = localColor,
                textAlign = TextAlign.End,
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = opponentScore?.toString() ?: "—",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (opponentScore != null) FontWeight.Bold else FontWeight.Normal,
            color = if (isLastOpponent) CrimsonAce else if (opponentScore != null) SepiaInk.copy(alpha = 0.8f) else SepiaMuted.copy(alpha = 0.35f),
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(0.75f)
                .padding(horizontal = 6.dp),
        )
    }
}
