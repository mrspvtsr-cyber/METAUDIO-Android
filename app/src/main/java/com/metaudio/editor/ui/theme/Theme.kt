
package com.metaudio.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Orange = Color(0xFFFF8A00)
val DarkBackground = Color(0xFF111318)
val DarkSurface = Color(0xFF1C2028)
val DarkCard = Color(0xFF252A33)
val TextWhite = Color(0xFFF5F5F5)
val TextGray = Color(0xFF9CA3AF)

private val MetaudioColors = darkColorScheme(
    primary = Orange,
    onPrimary = Color.Black,
    background = DarkBackground,
    onBackground = TextWhite,
    surface = DarkSurface,
    onSurface = TextWhite,
    secondary = Color(0xFFFFB347)
)

@Composable
fun MetaudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MetaudioColors,
        typography = Typography(),
        content = content
    )
}
