package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MarginMartColorScheme = lightColorScheme(
    primary = PlumPrimary,
    onPrimary = Color.White,
    primaryContainer = MagentaSoft,
    onPrimaryContainer = PlumDeep,
    secondary = ProfitEmerald,
    onSecondary = Color.White,
    secondaryContainer = ProfitEmeraldBg,
    onSecondaryContainer = ProfitEmerald,
    tertiary = AmberGold,
    onTertiary = InkPrimary,
    background = WarmIvoryBg,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = InkSecondary,
    outline = BorderWarm,
    error = DangerRed,
    onError = Color.White
)

@Composable
fun MarginMartTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MarginMartColorScheme,
        typography = Typography,
        content = content
    )
}
