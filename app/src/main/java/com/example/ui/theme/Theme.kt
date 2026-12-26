package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val GirlsColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = Color.White,
    primaryContainer = RoseContainer,
    onPrimaryContainer = OnRoseContainer,
    secondary = LavenderSecondary,
    onSecondary = Color.White,
    secondaryContainer = LavenderContainer,
    onSecondaryContainer = OnLavenderContainer,
    tertiary = GoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = BlushBackground,
    onBackground = PlumInk,
    surface = BlushSurface,
    onSurface = PlumInk,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = PlumMuted,
    outline = SoftBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFF5D0A1A)
)

private val ParentColorScheme = lightColorScheme(
    primary = ParentPrimary,
    onPrimary = Color.White,
    primaryContainer = ParentPrimaryContainer,
    onPrimaryContainer = Color(0xFF360B2D),
    secondary = RosePrimary,
    onSecondary = Color.White,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = OnRoseContainer,
    tertiary = GoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = ParentSurfaceBg,
    onBackground = PlumInk,
    surface = Color.White,
    onSurface = PlumInk,
    surfaceVariant = Color(0xFFF3EAF0),
    onSurfaceVariant = PlumMuted,
    outline = Color(0xFFE3CEDB),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFF5D0A1A)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun JawaEmmaTheme(
    isParentMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (isParentMode) ParentColorScheme else GirlsColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
