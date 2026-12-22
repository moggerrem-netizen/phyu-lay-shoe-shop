package com.example.phyulay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Navy = Color(0xFF0F172A)
val Navy2 = Color(0xFF1E293B)
val Gold = Color(0xFFF59E0B)
val Gold2 = Color(0xFFD4A14C)
val GoldLight = Color(0xFFF3D08A)
val GoldDark = Color(0xFFB8862B)
val GoldSoft = Color(0xFFFEF3C7)
val EspressoDark = Color(0xFF1A120B)
val EspressoTop = Color(0xFF24170C)
val EspressoBottom = Color(0xFF110B06)
val Cream = Color(0xFFF8F7F4)
val SurfaceWhite = Color(0xFFFFFFFF)
val Emerald = Color(0xFF10B981)
val Rose = Color(0xFFE11D48)
val Muted = Color(0xFF64748B)
val LineGray = Color(0xFFE2E8F0)
val AuthTextMuted = Color(0xFFA89B8C)
val AuthFieldBg = Color(0x14FFFFFF)
val AuthFieldBorder = Color(0x48D4A14C)

private val PhyuColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Navy2,
    onPrimaryContainer = GoldSoft,
    secondary = GoldDark,
    onSecondary = Navy,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Navy,
    tertiary = Emerald,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Navy,
    surface = SurfaceWhite,
    onSurface = Navy,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Muted,
    outline = LineGray,
    error = Rose,
    onError = Color.White
)

private val PhyuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PhyuLayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PhyuColors,
        shapes = PhyuShapes,
        content = content
    )
}
