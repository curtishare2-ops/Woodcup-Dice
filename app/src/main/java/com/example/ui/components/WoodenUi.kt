package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CedarTrim
import com.example.ui.theme.CrimsonAce
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltEmerald
import com.example.ui.theme.MahoganyElevated
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.OakHighlight
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RimShadow
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutDeep
import kotlin.math.sin

/**
 * Full-screen handcrafted mahogany woodgrain parlor backdrop with warm overhead lamp glow,
 * subtle vignette, and gently drifting warm brass dust motes.
 */
@Composable
fun MahoganyParlorBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "parlorAmbient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "moteDrift",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF2B190F))
            .drawBehind {
                val w = size.width
                val h = size.height

                // Warm mahogany horizontal plank base
                val plankCount = 7
                val plankH = h / plankCount
                for (i in 0 until plankCount) {
                    val y0 = i * plankH
                    val shade = if (i % 2 == 0) Color(0xFF3E2416) else Color(0xFF351E12)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(shade.copy(alpha = 0.95f), Color(0xFF2A180E)),
                            startY = y0,
                            endY = y0 + plankH,
                        ),
                        topLeft = Offset(0f, y0),
                        size = Size(w, plankH),
                    )
                    // Plank seam groove
                    drawLine(
                        color = RimShadow.copy(alpha = 0.65f),
                        start = Offset(0f, y0),
                        end = Offset(w, y0),
                        strokeWidth = 3f,
                    )
                    drawLine(
                        color = BrassBright.copy(alpha = 0.05f),
                        start = Offset(0f, y0 + 2.5f),
                        end = Offset(w, y0 + 2.5f),
                        strokeWidth = 1.5f,
                    )
                    // Subtle woodgrain fibers per plank
                    val fiberSteps = 6
                    for (f in 1..fiberSteps) {
                        val fy = y0 + (plankH / (fiberSteps + 1)) * f
                        drawLine(
                            color = RimShadow.copy(alpha = if (f % 2 == 0) 0.16f else 0.08f),
                            start = Offset(0f, fy + sin((i + f).toDouble()).toFloat() * 5f),
                            end = Offset(w, fy - sin((i * 2 + f).toDouble()).toFloat() * 7f),
                            strokeWidth = if (f == 3) 2.2f else 1.1f,
                        )
                    }
                }

                // Overhead warm parlor lamp radial glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x66E7B055),
                            Color(0x289B622A),
                            Color(0xAA120A05),
                        ),
                        center = Offset(w * 0.5f, h * 0.28f),
                        radius = maxOf(w, h) * 0.68f,
                    ),
                )

                // Subtle brass inlay outer border frame
                val inset = 10.dp.toPx()
                drawRoundRect(
                    color = BrassPrimary.copy(alpha = 0.24f),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2, h - inset * 2),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )

                // Softly floating warm brass dust motes
                val motes = listOf(
                    Triple(0.16f, 0.22f, 2.6f),
                    Triple(0.84f, 0.18f, 2.2f),
                    Triple(0.28f, 0.48f, 1.9f),
                    Triple(0.74f, 0.42f, 2.8f),
                    Triple(0.12f, 0.72f, 2.1f),
                    Triple(0.88f, 0.68f, 2.4f),
                    Triple(0.42f, 0.14f, 1.8f),
                    Triple(0.62f, 0.78f, 2.0f),
                )
                motes.forEachIndexed { idx, (fx, fy, rad) ->
                    val phase = (drift + idx * 0.13f) % 1f
                    val ox = sin(phase * Math.PI * 2).toFloat() * 14f
                    val oy = (0.5f - phase) * 32f
                    val alpha = (0.14f + 0.18f * sin(phase * Math.PI).toFloat()).coerceIn(0f, 0.35f)
                    drawCircle(
                        color = BrassBright.copy(alpha = alpha),
                        radius = rad.dp.toPx(),
                        center = Offset(w * fx + ox, h * fy + oy),
                    )
                }
            },
        content = content,
    )
}

/**
 * Custom vector emblem of a stitched leather-wrapped wooden dice cup with two tilted
 * ivory wooden dice peeking out the top rim.
 */
@Composable
fun WoodcupEmblem(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Soft golden halo behind emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BrassBright.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, h * 0.46f),
                    radius = w * 0.50f,
                ),
            )

            // Left tilted ivory die peeking out (shows 5 pips)
            rotate(degrees = -19f, pivot = Offset(cx - w * 0.17f, h * 0.36f)) {
                val ds = w * 0.29f
                val dx = cx - w * 0.17f - ds / 2f
                val dy = h * 0.30f - ds / 2f
                drawRoundRect(
                    color = RimShadow.copy(alpha = 0.42f),
                    topLeft = Offset(dx + 3f, dy + 5f),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFFFF8E8), Color(0xFFE7D0A5)),
                        start = Offset(dx, dy),
                        end = Offset(dx + ds, dy + ds),
                    ),
                    topLeft = Offset(dx, dy),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                )
                drawRoundRect(
                    color = BrassDeep,
                    topLeft = Offset(dx, dy),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                    style = Stroke(width = 2.2f),
                )
                val pr = ds * 0.088f
                val pOff = ds * 0.24f
                val dcx = dx + ds / 2f
                val dcy = dy + ds / 2f
                listOf(
                    Offset(dcx - pOff, dcy - pOff),
                    Offset(dcx + pOff, dcy - pOff),
                    Offset(dcx, dcy),
                    Offset(dcx - pOff, dcy + pOff),
                    Offset(dcx + pOff, dcy + pOff),
                ).forEach { pt -> drawCircle(SepiaInk, radius = pr, center = pt) }
            }

            // Right tilted ivory die peeking out (shows 3 pips)
            rotate(degrees = 16f, pivot = Offset(cx + w * 0.15f, h * 0.33f)) {
                val ds = w * 0.27f
                val dx = cx + w * 0.15f - ds / 2f
                val dy = h * 0.28f - ds / 2f
                drawRoundRect(
                    color = RimShadow.copy(alpha = 0.42f),
                    topLeft = Offset(dx + 3f, dy + 5f),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFFFF8E8), Color(0xFFE2C99B)),
                        start = Offset(dx, dy),
                        end = Offset(dx + ds, dy + ds),
                    ),
                    topLeft = Offset(dx, dy),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                )
                drawRoundRect(
                    color = BrassDeep,
                    topLeft = Offset(dx, dy),
                    size = Size(ds, ds),
                    cornerRadius = CornerRadius(ds * 0.2f),
                    style = Stroke(width = 2.2f),
                )
                val pr = ds * 0.09f
                val pOff = ds * 0.24f
                val dcx = dx + ds / 2f
                val dcy = dy + ds / 2f
                listOf(
                    Offset(dcx - pOff, dcy - pOff),
                    Offset(dcx, dcy),
                    Offset(dcx + pOff, dcy + pOff),
                ).forEach { pt -> drawCircle(CrimsonAce, radius = pr, center = pt) }
            }

            // Leather-wrapped tapered wooden cup body
            val topY = h * 0.38f
            val botY = h * 0.89f
            val topW = w * 0.62f
            val botW = w * 0.44f
            val cupPath = Path().apply {
                moveTo(cx - topW / 2f, topY)
                lineTo(cx + topW / 2f, topY)
                lineTo(cx + botW / 2f, botY)
                quadraticBezierTo(cx, botY + h * 0.055f, cx - botW / 2f, botY)
                close()
            }
            // Shadow beneath cup
            drawOval(
                color = RimShadow.copy(alpha = 0.55f),
                topLeft = Offset(cx - botW * 0.65f, botY - h * 0.02f),
                size = Size(botW * 1.3f, h * 0.095f),
            )
            // Cup body gradient
            drawPath(
                path = cupPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF422011), Color(0xFF814426), Color(0xFF5D2F19), Color(0xFF34180C)),
                    startX = cx - topW / 2f,
                    endX = cx + topW / 2f,
                ),
            )
            drawPath(
                path = cupPath,
                color = BrassDeep,
                style = Stroke(width = 2.6f),
            )

            // Cup top brass rim ellipse (dark emerald felt interior peeking inside)
            drawOval(
                color = FeltDeep,
                topLeft = Offset(cx - topW / 2f, topY - h * 0.055f),
                size = Size(topW, h * 0.11f),
            )
            drawOval(
                brush = Brush.horizontalGradient(listOf(BrassDeep, BrassBright, BrassPrimary, BrassDeep)),
                topLeft = Offset(cx - topW / 2f, topY - h * 0.055f),
                size = Size(topW, h * 0.11f),
                style = Stroke(width = 5.5f),
            )

            // Saddle stitching bands
            val stitchEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
            val sTopY = topY + h * 0.10f
            val sBotY = botY - h * 0.08f
            drawLine(
                color = BrassBright.copy(alpha = 0.62f),
                start = Offset(cx - topW * 0.42f, sTopY),
                end = Offset(cx + topW * 0.42f, sTopY),
                strokeWidth = 2.2f,
                pathEffect = stitchEffect,
            )
            drawLine(
                color = BrassBright.copy(alpha = 0.55f),
                start = Offset(cx - botW * 0.44f, sBotY),
                end = Offset(cx + botW * 0.44f, sBotY),
                strokeWidth = 2.2f,
                pathEffect = stitchEffect,
            )

            // Center lower brass collar band
            val bandY = topY + (botY - topY) * 0.68f
            val bandHalfW = (topW * 0.32f + botW * 0.68f) * 0.5f
            drawLine(
                brush = Brush.horizontalGradient(listOf(BrassDeep, BrassBright, BrassPrimary, BrassDeep)),
                start = Offset(cx - bandHalfW, bandY),
                end = Offset(cx + bandHalfW, bandY),
                strokeWidth = 6.5f,
            )
        }
    }
}

enum class PlankButtonVariant {
    OAK_BRASS,
    EMERALD_FELT,
    WALNUT_CARVED,
}

/**
 * Tactile beveled wooden-plank button with inner shadow, four antique brass corner rivets,
 * woodgrain striations, and physical press-down depth animation.
 */
@Composable
fun RivetedPlankButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PlankButtonVariant = PlankButtonVariant.OAK_BRASS,
    enabled: Boolean = true,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.65f),
        label = "plankPress",
    )

    val topFace = when (variant) {
        PlankButtonVariant.OAK_BRASS -> listOf(Color(0xFFB57B39), Color(0xFF7D4C22))
        PlankButtonVariant.EMERALD_FELT -> listOf(Color(0xFF216D4A), Color(0xFF12422D))
        PlankButtonVariant.WALNUT_CARVED -> listOf(Color(0xFF4F2F1D), Color(0xFF331D11))
    }
    val edgeColor = when (variant) {
        PlankButtonVariant.OAK_BRASS -> Color(0xFF44250E)
        PlankButtonVariant.EMERALD_FELT -> Color(0xFF0A2418)
        PlankButtonVariant.WALNUT_CARVED -> Color(0xFF190E08)
    }
    val borderBrush = Brush.verticalGradient(
        when {
            !enabled -> listOf(CedarTrim.copy(alpha = 0.4f), RimShadow.copy(alpha = 0.5f))
            variant == PlankButtonVariant.OAK_BRASS -> listOf(BrassBright, BrassDeep)
            variant == PlankButtonVariant.EMERALD_FELT -> listOf(BrassPrimary, Color(0xFF6B4F1F))
            else -> listOf(OakHighlight, RimShadow)
        }
    )

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        // Thick 3D carved bottom plank edge
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(edgeColor),
        )
        // Upper clickable plank face with rivets & press animation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .offset(y = pressOffset)
                .padding(bottom = 4.dp)
                .clip(shape)
                .background(
                    if (enabled) Brush.verticalGradient(topFace)
                    else Brush.verticalGradient(listOf(MahoganySurface, WalnutDark))
                )
                .drawBehind {
                    // Subtle woodgrain lines
                    val step = 8.dp.toPx()
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.11f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y + 1.5f),
                            strokeWidth = 1.2f,
                        )
                        y += step
                    }
                    // Inner warm top bevel highlight
                    drawLine(
                        color = BrassBright.copy(alpha = if (enabled) 0.28f else 0.06f),
                        start = Offset(8.dp.toPx(), 2.dp.toPx()),
                        end = Offset(size.width - 8.dp.toPx(), 2.dp.toPx()),
                        strokeWidth = 2f,
                    )
                    // Four antique brass corner rivets
                    val rOffX = 9.dp.toPx()
                    val rOffY = 9.dp.toPx()
                    val rRad = 2.6.dp.toPx()
                    val rivetColor = if (enabled) BrassBright else CedarTrim.copy(alpha = 0.5f)
                    listOf(
                        Offset(rOffX, rOffY),
                        Offset(size.width - rOffX, rOffY),
                        Offset(rOffX, size.height - rOffY),
                        Offset(size.width - rOffX, size.height - rOffY),
                    ).forEach { center ->
                        drawCircle(RimShadow.copy(alpha = 0.65f), radius = rRad + 1.1f, center = Offset(center.x + 1f, center.y + 1.2f))
                        drawCircle(rivetColor, radius = rRad, center = center)
                        drawCircle(Color.White.copy(alpha = 0.45f), radius = rRad * 0.38f, center = Offset(center.x - 0.8f, center.y - 0.8f))
                    }
                }
                .border(BorderStroke(1.6.dp, borderBrush), shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Handcrafted mahogany wood plank surface with subtle procedural grain lines, brass bevel,
 * and optional brass corner rivets.
 */
@Composable
fun WoodPlankSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderColor: Color = CedarTrim,
    borderWidth: Dp = 1.5.dp,
    elevated: Boolean = false,
    showRivets: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val topCol = if (elevated) OakHighlight.copy(alpha = 0.68f) else MahoganyElevated
    val botCol = if (elevated) MahoganySurface else WalnutDark

    Box(
        modifier = modifier
            .shadow(if (elevated) 8.dp else 4.dp, shape, ambientColor = RimShadow, spotColor = RimShadow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topCol, botCol)))
            .drawBehind {
                val step = 7.dp.toPx()
                var y = step
                var idx = 0
                while (y < size.height) {
                    val alpha = if (idx % 3 == 0) 0.14f else 0.06f
                    drawLine(
                        color = RimShadow.copy(alpha = alpha),
                        start = Offset(0f, y),
                        end = Offset(size.width, y + if (idx % 2 == 0) 2.5f else -2f),
                        strokeWidth = if (idx % 4 == 0) 2f else 1f,
                    )
                    y += step
                    idx++
                }
                drawLine(
                    color = BrassBright.copy(alpha = 0.14f),
                    start = Offset(0f, 1.5f),
                    end = Offset(size.width, 1.5f),
                    strokeWidth = 2f,
                )
                if (showRivets && size.width > 40f && size.height > 24f) {
                    val ox = 6.dp.toPx()
                    val oy = 6.dp.toPx()
                    val rad = 2.dp.toPx()
                    listOf(
                        Offset(ox, oy),
                        Offset(size.width - ox, oy),
                        Offset(ox, size.height - oy),
                        Offset(size.width - ox, size.height - oy),
                    ).forEach { pt ->
                        drawCircle(RimShadow.copy(alpha = 0.65f), radius = rad + 0.8f, center = Offset(pt.x + 0.8f, pt.y + 0.8f))
                        drawCircle(BrassPrimary, radius = rad, center = pt)
                    }
                }
            }
            .border(BorderStroke(borderWidth, borderColor), shape),
        content = content,
    )
}

@Composable
fun BrassEmbossedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val mod = modifier
        .heightIn(min = 52.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .shadow(
            elevation = if (enabled) 8.dp else 2.dp,
            shape = shape,
            ambientColor = RimShadow,
            spotColor = BrassPrimary.copy(alpha = 0.45f),
        )
        .border(
            BorderStroke(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    if (enabled) listOf(BrassBright, BrassDeep)
                    else listOf(CedarTrim.copy(alpha = 0.5f), RimShadow.copy(alpha = 0.5f))
                ),
            ),
            shape = shape,
        )

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BrassPrimary,
            contentColor = WalnutDeep,
            disabledContainerColor = MahoganyElevated,
            disabledContentColor = ParchmentMid.copy(alpha = 0.45f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = contentPadding,
        modifier = mod,
        content = content,
    )
}

@Composable
fun CarvedWoodButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    borderColor: Color = CedarTrim,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val mod = modifier
        .heightIn(min = 50.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .border(BorderStroke(1.5.dp, if (enabled) borderColor else CedarTrim.copy(alpha = 0.35f)), shape)

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MahoganyElevated,
            contentColor = ParchmentLight,
            disabledContainerColor = WalnutDark,
            disabledContentColor = ParchmentMid.copy(alpha = 0.38f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        contentPadding = contentPadding,
        modifier = mod,
        content = content,
    )
}

@Composable
fun MiniDieSlot(
    value: Int,
    held: Boolean,
    enabled: Boolean,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = when {
        held -> BrassBright
        enabled -> CedarTrim
        else -> WalnutDark
    }
    val bgTop = if (held) Color(0xFFFFF5DC) else ParchmentLight
    val bgBot = if (held) Color(0xFFE9CFA0) else ParchmentMid

    Surface(
        shape = shape,
        color = Color.Transparent,
        modifier = modifier
            .size(width = 52.dp, height = 52.dp)
            .testTag("die_slot_$index")
            .semantics {
                contentDescription = "Die ${index + 1}, showing $value, ${if (held) "held" else "free"}"
            }
            .shadow(if (held) 8.dp else 3.dp, shape, spotColor = if (held) BrassPrimary else RimShadow)
            .clip(shape)
            .background(
                if (enabled || held) Brush.verticalGradient(listOf(bgTop, bgBot))
                else Brush.verticalGradient(listOf(MahoganySurface, WalnutDark))
            )
            .border(BorderStroke(if (held) 2.5.dp else 1.2.dp, borderColor), shape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            DiePipsCanvas(
                value = value.coerceIn(1, 6),
                pipColor = when {
                    !enabled && !held -> ParchmentMid.copy(alpha = 0.25f)
                    value == 1 -> CrimsonAce
                    else -> SepiaInk
                },
                modifier = Modifier.size(34.dp),
            )
            if (held) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BrassPrimary)
                        .border(0.5.dp, SepiaInk, RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
fun DiePipsCanvas(
    value: Int,
    pipColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val a = 0.22f
        val c = 0.50f
        val b = 0.78f
        val r = (if (value == 1) w * 0.145f else w * 0.115f)
        val coords = when (value) {
            1 -> listOf(c to c)
            2 -> listOf(a to a, b to b)
            3 -> listOf(a to a, c to c, b to b)
            4 -> listOf(a to a, b to a, a to b, b to b)
            5 -> listOf(a to a, b to a, c to c, a to b, b to b)
            6 -> listOf(a to a, b to a, a to c, b to c, a to b, b to b)
            else -> emptyList()
        }
        coords.forEach { (fx, fy) ->
            drawCircle(
                color = pipColor,
                radius = r,
                center = Offset(w * fx, h * fy),
            )
        }
    }
}

@Composable
fun TabletopFeltBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    MahoganyParlorBackdrop(modifier = modifier, content = content)
}
