package com.example.phyulay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode { LIGHT, DARK, ESPRESSO }

data class PhyuPalette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val nav: Color,
    val nav2: Color,
    val navText: Color,
    val navMuted: Color,
    val gold: Color,
    val gold2: Color,
    val gold3: Color,
    val goldSoft: Color,
    val amber: Color,
    val green: Color,
    val red: Color,
    val blue: Color,
    val authTextMuted: Color,
    val authFieldBg: Color,
    val authFieldBorder: Color,
    val espressoDark: Color,
    val espressoTop: Color,
    val espressoBottom: Color
)

val LightPalette = PhyuPalette(
    bg = Color(0xFFF6F4EF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF1EFE9),
    text = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    border = Color(0xFFE5E2DA),
    nav = Color(0xFF0F172A),
    nav2 = Color(0xFF1E293B),
    navText = Color(0xFFFFFFFF),
    navMuted = Color(0xFF94A3B8),
    gold = Color(0xFFD4A14C),
    gold2 = Color(0xFFF3D08A),
    gold3 = Color(0xFFB8862B),
    goldSoft = Color(0xFFFEF3C7),
    amber = Color(0xFFF59E0B),
    green = Color(0xFF0E9F6E),
    red = Color(0xFFE11D48),
    blue = Color(0xFF3B82F6),
    authTextMuted = Color(0xFFA89B8C),
    authFieldBg = Color(0x14FFFFFF),
    authFieldBorder = Color(0x48D4A14C),
    espressoDark = Color(0xFF1A120B),
    espressoTop = Color(0xFF24170C),
    espressoBottom = Color(0xFF110B06)
)

val DarkPalette = PhyuPalette(
    bg = Color(0xFF080C14),
    surface = Color(0xFF111827),
    surface2 = Color(0xFF1A2233),
    text = Color(0xFFF8FAFC),
    muted = Color(0xFF94A3B8),
    border = Color(0x14FFFFFF),
    nav = Color(0xFF0B1120),
    nav2 = Color(0xFF1A2233),
    navText = Color(0xFFF8FAFC),
    navMuted = Color(0xFF94A3B8),
    gold = Color(0xFFF5C36B),
    gold2 = Color(0xFFFDE68A),
    gold3 = Color(0xFFD4A14C),
    goldSoft = Color(0xFF3A2E14),
    amber = Color(0xFFF59E0B),
    green = Color(0xFF34D399),
    red = Color(0xFFFB7185),
    blue = Color(0xFF60A5FA),
    authTextMuted = Color(0xFFA89B8C),
    authFieldBg = Color(0x14FFFFFF),
    authFieldBorder = Color(0x48D4A14C),
    espressoDark = Color(0xFF1A120B),
    espressoTop = Color(0xFF24170C),
    espressoBottom = Color(0xFF110B06)
)

val EspressoPalette = PhyuPalette(
    bg = Color(0xFF140D08),
    surface = Color(0xFF1F150D),
    surface2 = Color(0xFF2B1D12),
    text = Color(0xFFFBF3E6),
    muted = Color(0xFFB9A58D),
    border = Color(0x2ED4A14C),
    nav = Color(0xFF1A120B),
    nav2 = Color(0xFF2B1D12),
    navText = Color(0xFFFBF3E6),
    navMuted = Color(0xFFB9A58D),
    gold = Color(0xFFE4B35C),
    gold2 = Color(0xFFF7DCA2),
    gold3 = Color(0xFFC9943A),
    goldSoft = Color(0xFF3A2A12),
    amber = Color(0xFFF59E0B),
    green = Color(0xFF34D399),
    red = Color(0xFFFB7185),
    blue = Color(0xFF60A5FA),
    authTextMuted = Color(0xFFB9A58D),
    authFieldBg = Color(0x14FFFFFF),
    authFieldBorder = Color(0x48D4A14C),
    espressoDark = Color(0xFF1A120B),
    espressoTop = Color(0xFF24170C),
    espressoBottom = Color(0xFF110B06)
)

val LocalPhyuPalette = staticCompositionLocalOf { LightPalette }

// ===== Composable color getters (theme-aware, backward compatible) =====
val Cream: Color @Composable get() = LocalPhyuPalette.current.bg
val SurfaceWhite: Color @Composable get() = LocalPhyuPalette.current.surface
val SurfaceAlt: Color @Composable get() = LocalPhyuPalette.current.surface2
val Navy: Color @Composable get() = LocalPhyuPalette.current.nav
val Navy2: Color @Composable get() = LocalPhyuPalette.current.nav2
val Gold: Color @Composable get() = LocalPhyuPalette.current.gold
val Gold2: Color @Composable get() = LocalPhyuPalette.current.gold2
val GoldLight: Color @Composable get() = LocalPhyuPalette.current.gold2
val GoldDark: Color @Composable get() = LocalPhyuPalette.current.gold3
val GoldSoft: Color @Composable get() = LocalPhyuPalette.current.goldSoft
val EspressoDark: Color @Composable get() = LocalPhyuPalette.current.espressoDark
val EspressoTop: Color @Composable get() = LocalPhyuPalette.current.espressoTop
val EspressoBottom: Color @Composable get() = LocalPhyuPalette.current.espressoBottom
val Emerald: Color @Composable get() = LocalPhyuPalette.current.green
val Rose: Color @Composable get() = LocalPhyuPalette.current.red
val Muted: Color @Composable get() = LocalPhyuPalette.current.muted
val LineGray: Color @Composable get() = LocalPhyuPalette.current.border
val AuthTextMuted: Color @Composable get() = LocalPhyuPalette.current.authTextMuted
val AuthFieldBg: Color @Composable get() = LocalPhyuPalette.current.authFieldBg
val AuthFieldBorder: Color @Composable get() = LocalPhyuPalette.current.authFieldBorder
val PrimaryText: Color @Composable get() = LocalPhyuPalette.current.text
val AccentAmber: Color @Composable get() = LocalPhyuPalette.current.amber
val AccentBlue: Color @Composable get() = LocalPhyuPalette.current.blue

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
fun PhyuLayTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val palette = when (mode) {
        ThemeMode.LIGHT -> LightPalette
        ThemeMode.DARK -> DarkPalette
        ThemeMode.ESPRESSO -> EspressoPalette
    }
    val colorScheme = lightColorScheme(
        primary = palette.nav,
        onPrimary = Color.White,
        primaryContainer = palette.nav2,
        onPrimaryContainer = palette.goldSoft,
        secondary = palette.gold3,
        onSecondary = palette.nav,
        secondaryContainer = palette.goldSoft,
        onSecondaryContainer = palette.nav,
        tertiary = palette.green,
        onTertiary = Color.White,
        background = palette.bg,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surface2,
        onSurfaceVariant = palette.muted,
        outline = palette.border,
        error = palette.red,
        onError = Color.White
    )
    CompositionLocalProvider(LocalPhyuPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhyuTypography,
            shapes = PhyuShapes,
            content = content
        )
    }
}
