package com.example.phyulay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

private val PhyuTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, lineHeight = 18.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.5.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 13.sp)
)

private val PhyuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PhyuLayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PhyuColors,
        typography = PhyuTypography,
        shapes = PhyuShapes,
        content = content
    )
}
