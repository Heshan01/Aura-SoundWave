package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AppleRed,
    secondary = ApplePink,
    background = OledBlack,
    surface = AppleDarkGray,
    onBackground = PureWhite,
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFC7C7CC)
)

private val LightColorScheme = lightColorScheme(
    primary = AppleRed,
    secondary = ApplePink,
    background = PureWhite,
    surface = AppleLightGray,
    onBackground = OledBlack,
    onSurface = OledBlack,
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF8E8E93)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val activeAccent = accentColor ?: AppleRed
    
    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = activeAccent,
            secondary = activeAccent.copy(alpha = 0.8f)
        )
    } else {
        LightColorScheme.copy(
            primary = activeAccent,
            secondary = activeAccent.copy(alpha = 0.8f)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
