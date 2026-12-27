package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.model.isNightEmergencyHour
import com.example.model.resolveEffectiveThemeMode
import java.util.Calendar

@Immutable
data class LiquidPalette(
    val isDark: Boolean,
    val isNightTactical: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glowLeft: Color,
    val glowRight: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val dropletHighlight: Color,
    val emblemAlpha: Float,
    val cardBrush: Brush,
    val softBrush: Brush,
    val cardBorder: Color,
    val softBorder: Color,
    val accentGradient: Brush,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val mutedInk: Color,
    val navBarBg: Color,
    val borderStrokeDp: Dp = 1.dp,
)

private val DarkLiquidPalette = LiquidPalette(
    isDark = true,
    isNightTactical = false,
    bgTop = OceanTop,
    bgMid = DeepAbyss,
    bgBottom = OceanFloor,
    glowLeft = OceanTeal.copy(alpha = 0.72f),
    glowRight = OceanBlue.copy(alpha = 0.68f),
    wavePrimary = LiquidElectricCyan.copy(alpha = 0.14f),
    waveSecondary = LiquidNeonMint.copy(alpha = 0.13f),
    dropletHighlight = Color.White.copy(alpha = 0.55f),
    emblemAlpha = 0.22f,
    cardBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color(0x36081F26),
            0.45f to Color(0x2E061B21),
            1.0f to Color(0x38051A28),
        ),
    ),
    softBrush = Brush.linearGradient(colors = listOf(Color(0x22FFFFFF), Color(0x0AFFFFFF))),
    cardBorder = GlassBorderLine,
    softBorder = GlassSoftBorderLine,
    accentGradient = Brush.horizontalGradient(listOf(LiquidNeonMint, LiquidElectricCyan)),
    accentPrimary = LiquidNeonMint,
    accentSecondary = LiquidElectricCyan,
    onAccent = DeepControlInk,
    mutedInk = LiquidMutedInk,
    navBarBg = DeepAbyss.copy(alpha = 0.90f),
)

private val LightLiquidPalette = LiquidPalette(
    isDark = false,
    isNightTactical = false,
    bgTop = DayBgTop,
    bgMid = DayBgMid,
    bgBottom = DayBgBottom,
    glowLeft = Color(0x452BFF9A),
    glowRight = Color(0x3D22C8FF),
    wavePrimary = DayAccentSecondary.copy(alpha = 0.12f),
    waveSecondary = DayAccentPrimary.copy(alpha = 0.12f),
    dropletHighlight = Color.White.copy(alpha = 0.85f),
    emblemAlpha = 0.13f,
    cardBrush = Brush.linearGradient(
        colors = listOf(Color(0xD8FFFFFF), Color(0xC2EAF7F4)),
    ),
    softBrush = Brush.linearGradient(colors = listOf(Color(0xB8FFFFFF), Color(0x88E6F4F2))),
    cardBorder = DayAccentPrimary.copy(alpha = 0.28f),
    softBorder = DayAccentSecondary.copy(alpha = 0.22f),
    accentGradient = Brush.horizontalGradient(listOf(DayAccentPrimary, DayAccentSecondary)),
    accentPrimary = DayAccentPrimary,
    accentSecondary = DayAccentSecondary,
    onAccent = Color.White,
    mutedInk = DayMutedInk,
    navBarBg = Color(0xF0F4FBF9),
)

private val NightTacticalPalette = LiquidPalette(
    isDark = true,
    isNightTactical = true,
    bgTop = NightBgTop,
    bgMid = NightBgMid,
    bgBottom = NightBgBottom,
    glowLeft = Color(0x446E0D0D),
    glowRight = Color(0x2E7A5810),
    wavePrimary = NightCrimson.copy(alpha = 0.08f),
    waveSecondary = NightGold.copy(alpha = 0.06f),
    dropletHighlight = Color.Transparent,
    emblemAlpha = 0.14f,
    cardBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color(0xEC160404),
            0.5f to Color(0xEA0D0202),
            1.0f to Color(0xEC120402),
        ),
    ),
    softBrush = Brush.linearGradient(colors = listOf(Color(0x38280909), Color(0x28140404))),
    cardBorder = NightGold.copy(alpha = 0.72f),
    softBorder = NightCrimson.copy(alpha = 0.52f),
    accentGradient = Brush.horizontalGradient(listOf(NightCrimson, NightGold)),
    accentPrimary = NightGold,
    accentSecondary = NightCrimson,
    onAccent = Color(0xFF140202),
    mutedInk = NightMutedInk,
    navBarBg = Color(0xFA030000),
    borderStrokeDp = 1.5.dp,
)

val LocalLiquidPalette = staticCompositionLocalOf { DarkLiquidPalette }

private val LiquidDarkColorScheme = darkColorScheme(
    primary = LiquidNeonMint,
    onPrimary = DeepControlInk,
    primaryContainer = Color(0xFF0A4A3A),
    onPrimaryContainer = LiquidAquaInk,
    secondary = LiquidElectricCyan,
    onSecondary = DeepControlInk,
    secondaryContainer = Color(0xFF073A63),
    onSecondaryContainer = LiquidAquaInk,
    tertiary = WarningAmber,
    onTertiary = Color(0xFF2B1C00),
    error = EmergencyRed,
    onError = Color(0xFF1A0505),
    background = DeepAbyss,
    onBackground = LiquidAquaInk,
    surface = OceanTop,
    onSurface = LiquidAquaInk,
    surfaceVariant = Color(0xFF0B2B34),
    onSurfaceVariant = LiquidMutedInk,
    outline = GlassBorderLine,
    outlineVariant = GlassSoftBorderLine,
)

private val LiquidLightColorScheme = lightColorScheme(
    primary = DayAccentPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F4E6),
    onPrimaryContainer = DayInk,
    secondary = DayAccentSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5ECF8),
    onSecondaryContainer = DayInk,
    tertiary = Color(0xFFC27803),
    onTertiary = Color.White,
    error = Color(0xFFC62828),
    onError = Color.White,
    background = DayBgMid,
    onBackground = DayInk,
    surface = Color.White,
    onSurface = DayInk,
    surfaceVariant = Color(0xFFDDEEEB),
    onSurfaceVariant = DayMutedInk,
    outline = DayAccentPrimary.copy(alpha = 0.35f),
    outlineVariant = DayAccentSecondary.copy(alpha = 0.25f),
)

private val LiquidNightTacticalColorScheme = darkColorScheme(
    primary = NightGold,
    onPrimary = Color(0xFF140202),
    primaryContainer = Color(0xFF3A0F0F),
    onPrimaryContainer = NightInk,
    secondary = NightCrimson,
    onSecondary = Color(0xFF140202),
    secondaryContainer = Color(0xFF2C0808),
    onSecondaryContainer = NightInk,
    tertiary = NightGold,
    onTertiary = Color(0xFF140202),
    error = NightCrimson,
    onError = Color(0xFF140202),
    background = NightBgMid,
    onBackground = NightInk,
    surface = NightBgTop,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF240808),
    onSurfaceVariant = NightMutedInk,
    outline = NightGold.copy(alpha = 0.72f),
    outlineVariant = NightCrimson.copy(alpha = 0.52f),
)

private val LiquidShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun LiquidEmergenciasTheme(
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    isNightHour: Boolean = isNightEmergencyHour(com.example.util.TimeFormatters.currentChileHour()),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = resolveEffectiveThemeMode(themeMode, isNightHour, systemDark)
    val effectivePalette: LiquidPalette
    val colorScheme = when (effectiveMode) {
        AppThemeMode.LIGHT -> {
            effectivePalette = LightLiquidPalette
            LiquidLightColorScheme
        }
        AppThemeMode.DARK, AppThemeMode.AUTO -> {
            effectivePalette = DarkLiquidPalette
            LiquidDarkColorScheme
        }
        AppThemeMode.NIGHT_TACTICAL -> {
            effectivePalette = NightTacticalPalette
            LiquidNightTacticalColorScheme
        }
    }

    CompositionLocalProvider(LocalLiquidPalette provides effectivePalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LiquidShapes,
            content = content,
        )
    }
}
