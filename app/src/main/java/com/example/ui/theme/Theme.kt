package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.utils.AppLanguage
import com.example.utils.LocalAppLanguage

private val KaloriYarColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureWhiteSurface,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SaffronAccent,
    onSecondary = PureWhiteSurface,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = WaterColor,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = WaterContainer,
    onTertiaryContainer = InkPrimary,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = PureWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftCreamVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmBorder,
    outlineVariant = SoftCreamVariant,
    error = WarningCrimson,
    onError = PureWhiteSurface,
    errorContainer = WarningContainer,
    onErrorContainer = WarningCrimson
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
    content: @Composable () -> Unit
) {
    val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = KaloriYarColorScheme,
            typography = AppTypography,
            shapes = KaloriYarShapes,
            content = content
        )
    }
}
