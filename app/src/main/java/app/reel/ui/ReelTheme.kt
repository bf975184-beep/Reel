package app.reel.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ReelColors = darkColorScheme(
    primary = Color(0xFFFFB45C),
    secondary = Color(0xFFB4C7FF),
    background = Color(0xFF090B10),
    surface = Color(0xFF131720),
    surfaceVariant = Color(0xFF232936),
    onPrimary = Color(0xFF251300),
    onBackground = Color(0xFFF2F2F4),
    onSurface = Color(0xFFF2F2F4)
)

@Composable
fun ReelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ReelColors, content = content)
}
