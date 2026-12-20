package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TimberColorScheme = darkColorScheme(
    primary = BrassPrimary,
    onPrimary = WalnutDeep,
    primaryContainer = CedarTrim,
    onPrimaryContainer = ParchmentLight,
    secondary = FeltEmerald,
    onSecondary = ParchmentLight,
    secondaryContainer = FeltDeep,
    onSecondaryContainer = ParchmentMid,
    tertiary = BrassBright,
    onTertiary = WalnutDeep,
    background = WalnutDeep,
    onBackground = ParchmentLight,
    surface = MahoganySurface,
    onSurface = ParchmentLight,
    surfaceVariant = MahoganyElevated,
    onSurfaceVariant = ParchmentMid,
    outline = CedarTrim,
    outlineVariant = BrassDeep,
    error = CrimsonAce,
    onError = ParchmentLight,
)

private val TimberShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun TimberFiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TimberColorScheme,
        typography = TimberTypography,
        shapes = TimberShapes,
        content = content,
    )
}
