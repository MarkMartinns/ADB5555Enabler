package com.mark.adbenabler.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun AdbTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color(0xFF00272E),
            secondary = Success,
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceElevated,
            onSurface = TextPrimary,
            onBackground = TextPrimary,
            outline = Border
        ),
        shapes = AppShapes,
        content = content
    )
}
