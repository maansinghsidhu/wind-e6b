package com.northfield.winde6b.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.northfield.winde6b.data.local.ThemePreference

private val CockpitDarkColorScheme = darkColorScheme(
    primary = CockpitPrimaryDark,
    onPrimary = CockpitOnPrimaryDark,
    primaryContainer = CockpitPrimaryContainerDark,
    onPrimaryContainer = CockpitOnPrimaryContainerDark,
    secondary = CockpitSecondaryDark,
    onSecondary = CockpitOnSecondaryDark,
    secondaryContainer = CockpitSecondaryContainerDark,
    onSecondaryContainer = CockpitOnSecondaryContainerDark,
    tertiary = CockpitTertiaryDark,
    onTertiary = CockpitOnTertiaryDark,
    error = CockpitErrorDark,
    onError = CockpitOnErrorDark,
    background = CockpitBgDark,
    onBackground = CockpitOnSurfaceDark,
    surface = CockpitBgDark,
    onSurface = CockpitOnSurfaceDark,
    surfaceVariant = CockpitSurfaceDark,
    onSurfaceVariant = CockpitOnSurfaceVariantDark,
    surfaceContainerLowest = CockpitBgDark,
    surfaceContainerLow = CockpitSurfaceLowDark,
    surfaceContainer = CockpitSurfaceDark,
    surfaceContainerHigh = CockpitSurfaceHighDark,
    outline = CockpitOutlineDark,
)

private val CockpitLightColorScheme = lightColorScheme(
    primary = CockpitPrimaryLight,
    onPrimary = CockpitOnPrimaryLight,
    primaryContainer = CockpitPrimaryContainerLight,
    onPrimaryContainer = CockpitOnPrimaryContainerLight,
    secondary = CockpitSecondaryLight,
    onSecondary = CockpitOnSecondaryLight,
    secondaryContainer = CockpitSecondaryContainerLight,
    onSecondaryContainer = CockpitOnSecondaryContainerLight,
    tertiary = CockpitTertiaryLight,
    onTertiary = CockpitOnTertiaryLight,
    error = CockpitErrorLight,
    onError = CockpitOnErrorLight,
    background = CockpitBgLight,
    onBackground = CockpitOnSurfaceLight,
    surface = CockpitBgLight,
    onSurface = CockpitOnSurfaceLight,
    surfaceVariant = CockpitSurfaceLight,
    onSurfaceVariant = CockpitOnSurfaceVariantLight,
    surfaceContainerLowest = CockpitSurfaceLowLight,
    surfaceContainerLow = CockpitSurfaceLowLight,
    surfaceContainer = CockpitSurfaceLight,
    surfaceContainerHigh = CockpitSurfaceHighLight,
    outline = CockpitOutlineLight,
)

@Composable
fun WindE6BTheme(
    themePreference: ThemePreference = ThemePreference.DARK_COCKPIT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK_COCKPIT -> true
        ThemePreference.LIGHT_KNEEBOARD -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> CockpitDarkColorScheme
        else -> CockpitLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WindE6BTypography,
        content = content,
    )
}
