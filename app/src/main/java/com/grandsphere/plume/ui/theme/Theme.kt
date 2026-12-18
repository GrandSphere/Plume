package com.grandsphere.plume.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

val Bubble = Color(0xFF2A2A2E)
val CheatRed = Color(0xFFFF8A80)
val ExerciseGreen = Color(0xFF81C784)
val MorningBlue = Color(0xFF8AB4F8)
val AfternoonAmber = Color(0xFFFDD663)
val NightPurple = Color(0xFFC58AF9)

@Composable
fun PlumeTheme(
    fontScale: Float = 1f,
    appFontColor: Int = 0xFFE8EAED.toInt(),
    backgroundColor: Int = 0xFF000000.toInt(),
    actionColor: Int = 0xFFE6D6F5.toInt(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = backgroundColor
            window.navigationBarColor = backgroundColor
            if (Build.VERSION.SDK_INT >= 29) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }
    val density = LocalDensity.current
    val onDark = Color(appFontColor)
    val bg = Color(backgroundColor)
    val action = Color(actionColor)
    val scheme = darkColorScheme(
        primary = onDark,
        onPrimary = bg,
        background = bg,
        onBackground = onDark,
        surface = bg,
        onSurface = onDark,
        surfaceVariant = Bubble,
        outline = Color(0xFF5F6368),
        secondaryContainer = action,
        onSecondaryContainer = bg,
    )
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale * fontScale.coerceIn(0.7f, 1.4f),
        ),
    ) {
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides onDark, content = content)
        }
    }
}
