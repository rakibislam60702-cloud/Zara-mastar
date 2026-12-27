package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ZaraDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = InkOnAccent,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = RoyalViolet,
    onSecondary = InkOnAccent,
    secondaryContainer = RoyalVioletContainer,
    onSecondaryContainer = RoyalVioletBright,
    tertiary = CyanGlow,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = InkPrimary,
    surface = NavySurface,
    onSurface = InkPrimary,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyCanvas,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceElevated,
    surfaceContainerHighest = NavySurfaceHigh,
    outline = NavyBorder,
    outlineVariant = NavyBorderSubtle,
    error = AlertRed,
    onError = InkOnAccent,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRedBright
)

val ZaraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ZaraMasterAdminTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ZaraDarkColorScheme,
        typography = ZaraTypography,
        shapes = ZaraShapes,
        content = content
    )
}
