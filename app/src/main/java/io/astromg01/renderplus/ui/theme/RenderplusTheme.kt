package io.astromg01.renderplus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RenderplusColors = darkColorScheme(
    primary = Color(0xFF8B9BFF),
    onPrimary = Color(0xFF11152D),
    secondary = Color(0xFF8EDBD2),
    background = Color(0xFF0B0D12),
    surface = Color(0xFF141821),
    surfaceVariant = Color(0xFF202633),
    onBackground = Color(0xFFE9ECF4),
    onSurface = Color(0xFFE9ECF4),
    onSurfaceVariant = Color(0xFFA8B0C0),
    outline = Color(0xFF343D4D)
)

@Composable
fun RenderplusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RenderplusColors,
        content = content
    )
}
