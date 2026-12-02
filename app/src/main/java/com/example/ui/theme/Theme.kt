package com.example.ui.theme

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.utils.AppLanguage
import com.example.utils.LocalAppLanguage

private val KaloriYarLightColorScheme = lightColorScheme(
    primary = LightKaloriYarPalette.primary,
    onPrimary = LightKaloriYarPalette.onPrimary,
    primaryContainer = LightKaloriYarPalette.primaryContainer,
    onPrimaryContainer = LightKaloriYarPalette.onPrimaryContainer,
    secondary = LightKaloriYarPalette.secondary,
    onSecondary = LightKaloriYarPalette.onSecondary,
    secondaryContainer = LightKaloriYarPalette.secondaryContainer,
    onSecondaryContainer = LightKaloriYarPalette.onSecondaryContainer,
    tertiary = LightKaloriYarPalette.water,
    onTertiary = LightKaloriYarPalette.onBrandWhite,
    tertiaryContainer = LightKaloriYarPalette.waterContainer,
    onTertiaryContainer = LightKaloriYarPalette.inkPrimary,
    background = LightKaloriYarPalette.background,
    onBackground = LightKaloriYarPalette.inkPrimary,
    surface = LightKaloriYarPalette.surface,
    onSurface = LightKaloriYarPalette.inkPrimary,
    surfaceVariant = LightKaloriYarPalette.surfaceVariant,
    onSurfaceVariant = LightKaloriYarPalette.inkSecondary,
    outline = LightKaloriYarPalette.border,
    outlineVariant = LightKaloriYarPalette.surfaceVariant,
    error = LightKaloriYarPalette.warning,
    onError = LightKaloriYarPalette.onBrandWhite,
    errorContainer = LightKaloriYarPalette.warningContainer,
    onErrorContainer = LightKaloriYarPalette.warning
)

private val KaloriYarDarkColorScheme = darkColorScheme(
    primary = DarkKaloriYarPalette.primary,
    onPrimary = DarkKaloriYarPalette.onPrimary,
    primaryContainer = DarkKaloriYarPalette.primaryContainer,
    onPrimaryContainer = DarkKaloriYarPalette.onPrimaryContainer,
    secondary = DarkKaloriYarPalette.secondary,
    onSecondary = DarkKaloriYarPalette.onSecondary,
    secondaryContainer = DarkKaloriYarPalette.secondaryContainer,
    onSecondaryContainer = DarkKaloriYarPalette.onSecondaryContainer,
    tertiary = DarkKaloriYarPalette.water,
    onTertiary = DarkKaloriYarPalette.onBrandWhite,
    tertiaryContainer = DarkKaloriYarPalette.waterContainer,
    onTertiaryContainer = DarkKaloriYarPalette.inkPrimary,
    background = DarkKaloriYarPalette.background,
    onBackground = DarkKaloriYarPalette.inkPrimary,
    surface = DarkKaloriYarPalette.surface,
    onSurface = DarkKaloriYarPalette.inkPrimary,
    surfaceVariant = DarkKaloriYarPalette.surfaceVariant,
    onSurfaceVariant = DarkKaloriYarPalette.inkSecondary,
    outline = DarkKaloriYarPalette.border,
    outlineVariant = DarkKaloriYarPalette.surfaceVariant,
    error = DarkKaloriYarPalette.warning,
    onError = DarkKaloriYarPalette.onBrandWhite,
    errorContainer = DarkKaloriYarPalette.warningContainer,
    onErrorContainer = DarkKaloriYarPalette.warningLight
)

val KaloriYarShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KaloriYarTheme(
    language: AppLanguage = AppLanguage.FA,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    // Explicitly check UI_MODE_NIGHT_YES so devices without system dark mode (UI_MODE_NIGHT_UNDEFINED/NO) default to Light.
    val uiMode = LocalConfiguration.current.uiMode
    val systemDark = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val palette = if (useDarkTheme) DarkKaloriYarPalette else LightKaloriYarPalette
    val colorScheme = if (useDarkTheme) KaloriYarDarkColorScheme else KaloriYarLightColorScheme
    val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Keep system status bar & navigation bar icon contrast synced with Light/Dark mode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalAppLanguage provides language,
        LocalKaloriYarColors provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = KaloriYarShapes,
            content = content
        )
    }
}
