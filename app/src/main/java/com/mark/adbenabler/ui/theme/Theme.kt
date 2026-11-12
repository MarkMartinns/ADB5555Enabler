package com.mark.adbenabler.ui.theme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
@Composable fun AdbTheme(content: @Composable () -> Unit) {
 MaterialTheme(colorScheme = darkColorScheme(primary = Accent, onPrimary = Color(0xFF003834), background = Background, surface = Surface, onSurface = Color(0xFFF3F5FA), onBackground = Color(0xFFF3F5FA)), shapes = AppShapes, content = content)
}
