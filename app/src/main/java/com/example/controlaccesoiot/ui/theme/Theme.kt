package com.example.controlaccesoiot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val DarkColorScheme = darkColorScheme(
    primary = LottieCyanPrimaryDark,
    onPrimary = OnLottieCyanPrimaryDark,
    primaryContainer = LottieBlueContainerDark,
    onPrimaryContainer = OnLottieBlueContainerDark,
    secondary = LottieMagentaSecondaryDark,
    onSecondary = OnLottieMagentaSecondaryDark,
    secondaryContainer = LottieVioletContainerDark,
    onSecondaryContainer = OnLottieVioletContainerDark,
    tertiary = LottieAmberTertiaryDark,
    onTertiary = OnLottieAmberTertiaryDark,
    tertiaryContainer = LottieAmberContainerDark,
    onTertiaryContainer = OnLottieAmberContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = LottieBluePrimaryLight,
    onPrimary = OnLottieBluePrimaryLight,
    primaryContainer = LottieCyanContainerLight,
    onPrimaryContainer = OnLottieCyanContainerLight,
    secondary = LottieVioletSecondaryLight,
    onSecondary = OnLottieVioletSecondaryLight,
    secondaryContainer = LottieVioletContainerLight,
    onSecondaryContainer = OnLottieVioletContainerLight,
    tertiary = LottieCoralTertiaryLight,
    onTertiary = OnLottieCoralTertiaryLight,
    tertiaryContainer = LottieCoralContainerLight,
    onTertiaryContainer = OnLottieCoralContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusPalette }

object AppTheme {
    val statusColors: StatusColorPalette
        @Composable get() = LocalStatusColors.current
}

@Composable
fun ControlAccesoIoTTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusPalette = if (darkTheme) DarkStatusPalette else LightStatusPalette

    CompositionLocalProvider(LocalStatusColors provides statusPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
