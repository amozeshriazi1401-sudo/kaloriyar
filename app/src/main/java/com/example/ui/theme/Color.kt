package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Warm Organic Minimalism theme mode preference.
 */
enum class AppThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * Complete theme-aware color tokens for KaloriYar ("مینیمالیسم گرم و ارگانیک").
 * Implements both Light & Dark palettes with consistent semantic nutrition & activity data colors.
 */
@Immutable
data class KaloriYarPalette(
    val isDark: Boolean,
    // Core Surfaces & Canvas
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,

    // Brand Primary (Healthy Emerald / Mint)
    val primary: Color,
    val primaryDark: Color,       // Readable accent ink on containers & light cards
    val primaryLight: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val onPrimaryContainer: Color,
    val heroBannerStart: Color,   // Rich dark-compatible gradient start (always paired with onBrandWhite)
    val heroBannerEnd: Color,     // Rich dark-compatible gradient end

    // Brand Secondary (Warm Persian Saffron / Amber Gold)
    val secondary: Color,
    val secondaryLight: Color,
    val secondaryContainer: Color,
    val onSecondary: Color,
    val onSecondaryContainer: Color,

    // Typography Inks
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val onBrandWhite: Color,

    // Semantic Data Colors (fixed meaning across Dashboard, Charts, Food Cards & Activity)
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val water: Color,
    val waterContainer: Color,
    val exercise: Color,
    val exerciseContainer: Color,

    // Status & Supportive Feedback
    val warning: Color,
    val warningLight: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val caution: Color,
    val cautionContainer: Color
)

/**
 * Light Mode — Warm Organic Minimalism (سبز سلامت + گرمای ایرانی)
 * Background: #F7F8F5 | Cards: #FFFFFF | Primary: #1B7F5C | Accent: #E09F3E | Text: #1E2421
 */
val LightKaloriYarPalette = KaloriYarPalette(
    isDark = false,
    background = Color(0xFFF7F8F5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEFF1EC),
    border = Color(0xFFE2E6DE),

    primary = Color(0xFF1B7F5C),
    primaryDark = Color(0xFF135C42),
    primaryLight = Color(0xFF34B38A),
    primaryContainer = Color(0xFFE1F3EC),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF0B3A29),
    heroBannerStart = Color(0xFF1B7F5C),
    heroBannerEnd = Color(0xFF125A41),

    secondary = Color(0xFFE09F3E),
    secondaryLight = Color(0xFFF0B454),
    secondaryContainer = Color(0xFFFCF2E1),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF4D3106),

    inkPrimary = Color(0xFF1E2421),
    inkSecondary = Color(0xFF4C5751),
    inkMuted = Color(0xFF707B75),
    onBrandWhite = Color(0xFFFFFFFF),

    // Semantic Nutrition & Activity Colors
    protein = Color(0xFF4F46E5),          // Indigo / Blue-Violet — strength & muscle
    carbs = Color(0xFFF59E0B),            // Warm Amber — energy
    fat = Color(0xFFEC4899),              // Soft Magenta / Rose — distinct & legible
    water = Color(0xFF0EA5E9),            // Clear Sky Turquoise — hydration
    waterContainer = Color(0xFFE0F4FE),
    exercise = Color(0xFFF97316),         // Energetic Orange — Apple/Samsung Health vibe
    exerciseContainer = Color(0xFFFFEFE3),

    // Supportive Warning & Status
    warning = Color(0xFFD9534F),          // Soft Terracotta Brick Red — encouraging, not harsh
    warningLight = Color(0xFFE67874),
    warningContainer = Color(0xFFFBECEB),
    success = Color(0xFF1B7F5C),
    successContainer = Color(0xFFE1F3EC),
    caution = Color(0xFFE09F3E),
    cautionContainer = Color(0xFFFCF2E1)
)

/**
 * Dark Mode — Calm Botanical Charcoal (زغالی-سبز تیره + نعنایی ملایم + طلایی-کهربایی)
 * Background: #111513 | Cards: #1B211E | Primary: #34B38A | Accent: #F0B454 | Text: #EDF1EE
 */
val DarkKaloriYarPalette = KaloriYarPalette(
    isDark = true,
    background = Color(0xFF111513),
    surface = Color(0xFF1B211E),
    surfaceVariant = Color(0xFF252D29),
    border = Color(0xFF2F3A35),

    primary = Color(0xFF34B38A),
    primaryDark = Color(0xFF6CD6B3),      // Luminous mint ink readable on dark surfaces/containers
    primaryLight = Color(0xFF5FD0AB),
    primaryContainer = Color(0xFF1A3A2F),
    onPrimary = Color(0xFF09251B),
    onPrimaryContainer = Color(0xFFBDF2DF),
    heroBannerStart = Color(0xFF1B6E52),
    heroBannerEnd = Color(0xFF114433),

    secondary = Color(0xFFF0B454),
    secondaryLight = Color(0xFFF7CA7E),
    secondaryContainer = Color(0xFF3A2D17),
    onSecondary = Color(0xFF2B1C04),
    onSecondaryContainer = Color(0xFFFDE8C3),

    inkPrimary = Color(0xFFEDF1EE),
    inkSecondary = Color(0xFFB9C3BD),
    inkMuted = Color(0xFF8E9A93),
    onBrandWhite = Color(0xFFF6FAF7),

    // Semantic Nutrition & Activity Colors (tuned for crisp dark-card readability)
    protein = Color(0xFF6366F1),          // Luminous Indigo — high contrast on #1B211E
    carbs = Color(0xFFF59E0B),            // Warm Amber
    fat = Color(0xFFEC4899),              // Soft Magenta / Rose
    water = Color(0xFF0EA5E9),            // Clear Sky Turquoise
    waterContainer = Color(0xFF123040),
    exercise = Color(0xFFF97316),         // Energetic Orange
    exerciseContainer = Color(0xFF3A2213),

    // Supportive Warning & Status
    warning = Color(0xFFD9534F),          // Soft Terracotta Brick Red
    warningLight = Color(0xFFE87975),
    warningContainer = Color(0xFF3B2020),
    success = Color(0xFF34B38A),
    successContainer = Color(0xFF1A3A2F),
    caution = Color(0xFFF0B454),
    cautionContainer = Color(0xFF3A2D17)
)

val LocalKaloriYarColors = staticCompositionLocalOf { LightKaloriYarPalette }

// Theme-aware semantic accessors (auto-switch seamlessly between Light and Dark mode)
val EmeraldPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.primary

val EmeraldDark: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.primaryDark

val EmeraldLight: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.primaryLight

val EmeraldContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.primaryContainer

val OnEmeraldContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.onPrimaryContainer

val EmeraldHeroStart: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.heroBannerStart

val EmeraldHeroEnd: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.heroBannerEnd

val SaffronAccent: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.secondary

val SaffronLight: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.secondaryLight

val SaffronContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.secondaryContainer

val OnSaffronContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.onSecondaryContainer

val CreamBackground: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.background

val PureWhiteSurface: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.surface

val SoftCreamVariant: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.surfaceVariant

val WarmBorder: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.border

val InkPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.inkPrimary

val InkSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.inkSecondary

val InkMuted: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.inkMuted

val OnBrandWhite: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.onBrandWhite

// Fixed Semantic Data Colors
val ProteinColor: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.protein

val CarbsColor: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.carbs

val FatColor: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.fat

val WaterColor: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.water

val WaterContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.waterContainer

val ExerciseColor: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.exercise

val ExerciseContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.exerciseContainer

val WarningCrimson: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.warning

val WarningLight: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.warningLight

val WarningContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.warningContainer

val SuccessGreen: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.success

val SuccessContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.successContainer

val CautionAmber: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.caution

val CautionContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKaloriYarColors.current.cautionContainer
