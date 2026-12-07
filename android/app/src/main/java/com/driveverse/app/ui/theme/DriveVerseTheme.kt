package com.driveverse.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.driveverse.app.core.datastore.AppThemeMode

private val LightColors = lightColorScheme(
    primary = DriveVerseColors.ElectricBlue,
    onPrimary = Color.White,
    secondary = DriveVerseColors.Cyan,
    onSecondary = DriveVerseColors.DeepNavy,
    tertiary = DriveVerseColors.Emerald,
    error = DriveVerseColors.EmergencyRed,
    background = DriveVerseColors.LightBackground,
    onBackground = DriveVerseColors.DarkText,
    surface = DriveVerseColors.LightSurface,
    onSurface = DriveVerseColors.DarkText,
    surfaceVariant = Color(0xFFE9EFF7),
    onSurfaceVariant = Color(0xFF445268),
    outline = Color(0xFF75839A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DB5FF),
    onPrimary = DriveVerseColors.DeepNavy,
    secondary = Color(0xFF67DDF0),
    onSecondary = DriveVerseColors.DeepNavy,
    tertiary = Color(0xFF6EE7A0),
    error = Color(0xFFFF8A80),
    background = DriveVerseColors.DeepNavy,
    onBackground = DriveVerseColors.LightText,
    surface = DriveVerseColors.MidnightBlue,
    onSurface = DriveVerseColors.LightText,
    surfaceVariant = Color(0xFF223047),
    onSurfaceVariant = Color(0xFFD1DAE8),
    outline = Color(0xFF8A9BB2),
)

@Composable
fun DriveVerseTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = Typography(),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
}
