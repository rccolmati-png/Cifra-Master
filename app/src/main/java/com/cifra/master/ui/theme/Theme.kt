package com.cifra.master.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Palette.Moss,
    onPrimary = Palette.IvoryLight,
    primaryContainer = Palette.MossMist,
    onPrimaryContainer = Palette.MossDark,
    secondary = Palette.Petrol,
    onSecondary = Palette.IvoryLight,
    secondaryContainer = Palette.PetrolMist,
    onSecondaryContainer = Palette.Petrol,
    tertiary = Palette.Gold,
    onTertiary = Palette.Ink,
    tertiaryContainer = Palette.GoldMist,
    onTertiaryContainer = Palette.Ink,
    background = Palette.Ivory,
    onBackground = Palette.Ink,
    surface = Palette.IvoryLight,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Parchment,
    onSurfaceVariant = Palette.InkSoft,
    surfaceContainerLowest = Palette.IvoryLight,
    surfaceContainerLow = Palette.IvoryLight,
    surfaceContainer = Palette.Parchment,
    surfaceContainerHigh = Palette.Parchment,
    surfaceContainerHighest = Palette.ParchmentDeep,
    outline = Palette.Gold,
    outlineVariant = Palette.ParchmentDeep,
    error = Palette.Wine,
)

private val DarkColors = darkColorScheme(
    primary = Palette.GoldBright,
    onPrimary = Palette.MossDark,
    primaryContainer = Palette.Moss,
    onPrimaryContainer = Palette.NightText,
    secondary = Palette.PetrolLight,
    onSecondary = Palette.NightBg,
    secondaryContainer = Color(0xFF173A47),
    onSecondaryContainer = Palette.NightText,
    tertiary = Palette.GoldBright,
    onTertiary = Palette.NightBg,
    tertiaryContainer = Color(0xFF3B3222),
    onTertiaryContainer = Palette.NightText,
    background = Palette.NightBg,
    onBackground = Palette.NightText,
    surface = Palette.NightSurface,
    onSurface = Palette.NightText,
    surfaceVariant = Palette.NightSurfaceHigh,
    onSurfaceVariant = Palette.NightTextSoft,
    surfaceContainerLowest = Palette.NightBg,
    surfaceContainerLow = Palette.NightSurface,
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Palette.NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2F3A33),
    outline = Palette.Gold,
    outlineVariant = Color(0xFF3A443D),
    error = Color(0xFFE08A7A),
)

/** Cores adicionais da identidade (não cobertas pelo Material). */
@Immutable
data class Brand(
    val paper: Color,
    val paperEdge: Color,
    val ink: Color,
    val inkSoft: Color,
    val gold: Color,
    val copper: Color,
    val chord: Color,
    val section: Color,
    val diagramWood: Color,
    val diagramLine: Color,
    val diagramDot: Color,
    val diagramDotText: Color,
    val common: Color,
    val onlyFirst: Color,
    val onlySecond: Color,
    val isDark: Boolean,
)

private val LightBrand = Brand(
    paper = Palette.Ivory, paperEdge = Palette.ParchmentDeep, ink = Palette.Ink, inkSoft = Palette.InkSoft,
    gold = Palette.Gold, copper = Palette.Copper, chord = Palette.Moss, section = Palette.Copper,
    diagramWood = Palette.IvoryLight, diagramLine = Palette.Ink, diagramDot = Palette.MossDark, diagramDotText = Palette.IvoryLight,
    common = Palette.Gold, onlyFirst = Palette.Moss, onlySecond = Palette.Petrol, isDark = false,
)

private val DarkBrand = Brand(
    paper = Palette.NightBg, paperEdge = Palette.NightSurfaceHigh, ink = Palette.NightText, inkSoft = Palette.NightTextSoft,
    gold = Palette.GoldBright, copper = Color(0xFFD08A5A), chord = Palette.GoldBright, section = Color(0xFFD08A5A),
    diagramWood = Palette.NightSurface, diagramLine = Palette.NightText, diagramDot = Palette.GoldBright, diagramDotText = Palette.NightBg,
    common = Palette.GoldBright, onlyFirst = Color(0xFF8FB596), onlySecond = Palette.PetrolLight, isDark = true,
)

val LocalBrand = staticCompositionLocalOf { LightBrand }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun CifraMasterTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalBrand provides if (dark) DarkBrand else LightBrand) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = AppTypography, content = content)
    }
}

object CifraTheme {
    val brand: Brand @Composable get() = LocalBrand.current
}
