package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = MedicalPrimaryDark,
    secondary = MedicalSecondaryDark,
    tertiary = MedicalTertiaryDark,
    background = MedicalBackgroundDark,
    surface = MedicalSurfaceDark,
    onPrimary = MedicalBackgroundDark,
    onSecondary = MedicalBackgroundDark,
    onTertiary = MedicalBackgroundDark,
    onBackground = MedicalTextLight,
    onSurface = MedicalTextLight,
    error = MedicalAccentDark
)

private val LightColorScheme = lightColorScheme(
    primary = MedicalPrimary,
    secondary = MedicalSecondary,
    tertiary = MedicalTertiary,
    background = MedicalBackground,
    surface = MedicalSurface,
    onPrimary = MedicalSurface,
    onSecondary = MedicalSurface,
    onTertiary = MedicalSurface,
    onBackground = MedicalTextDark,
    onSurface = MedicalTextDark,
    error = MedicalAccent
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Set to false to enforce our custom, premium MediVerse design instead of generic dynamic Android colors
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
