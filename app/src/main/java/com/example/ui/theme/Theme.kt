package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StickmanDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ElevatedCard,
    onPrimaryContainer = ElectricCyan,
    secondary = CrimsonBlaze,
    onSecondary = CrispBone,
    secondaryContainer = Color(0xFF38161B),
    onSecondaryContainer = CrimsonBlaze,
    tertiary = SolarGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = CrispBone,
    surface = CharcoalSurface,
    onSurface = CrispBone,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = MutedSlate,
    outline = OutlineSubtle,
    error = CrimsonBlaze,
    onError = CrispBone
)

val AppShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp)
)

@Composable
fun StickmanBlitzTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StickmanDarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
