package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowsDarkColorScheme = darkColorScheme(
    primary = CrownGold,
    onPrimary = ObsidianNight,
    primaryContainer = CrownGoldDark,
    onPrimaryContainer = BoneText,
    secondary = CrystalCyan,
    onSecondary = ObsidianNight,
    secondaryContainer = CrystalCyanDim,
    onSecondaryContainer = BoneText,
    tertiary = EldoriaEmerald,
    onTertiary = BoneText,
    background = ObsidianNight,
    onBackground = BoneText,
    surface = DeepSlate,
    onSurface = BoneText,
    surfaceVariant = StonePanel,
    onSurfaceVariant = MutedMist,
    outline = StoneBorder,
    error = CrimsonEmber,
    onError = BoneText
)

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

@Composable
fun ShadowsOfTheLostKingdomTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShadowsDarkColorScheme,
        typography = Typography,
        shapes = PixelShapes,
        content = content
    )
}
