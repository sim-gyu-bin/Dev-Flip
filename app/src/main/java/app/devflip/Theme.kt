package app.devflip

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFF51FF91),
    onPrimary = Color(0xFF002D16),
    primaryContainer = Color(0xFF51FF91),
    onPrimaryContainer = Color(0xFF002D16),
    secondaryContainer = Color(0xFF25282A),
    onSecondaryContainer = Color(0xFFF2F4F5),
    background = Color.Black,
    onBackground = Color(0xFFF2F4F5),
    surface = Color.Black,
    onSurface = Color(0xFFF2F4F5),
    onSurfaceVariant = Color(0xFFADB4BB),
    surfaceContainerLow = Color(0xFF101214),
    surfaceContainer = Color(0xFF16181B),
    surfaceContainerHighest = Color(0xFF34383D),
    outline = Color(0xFF939A9F),
    outlineVariant = Color(0xFF35393C),
)

private val Day = lightColorScheme(
    primary = Color(0xFF006C36),
    onPrimary = Color.White,
    primaryContainer = Night.primaryContainer,
    onPrimaryContainer = Night.onPrimaryContainer,
    secondaryContainer = Color(0xFFE2E7E9),
    onSecondaryContainer = Color(0xFF212629),
    background = Color(0xFFF3F6F7),
    onBackground = Color(0xFF121517),
    surface = Color(0xFFF3F6F7),
    onSurface = Color(0xFF121517),
    onSurfaceVariant = Color(0xFF50585E),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHighest = Color(0xFFD3D9DC),
    outline = Color(0xFF71797F),
    outlineVariant = Color(0xFFDCE1E4),
)

@Composable
internal fun DevFlipTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Night else Day, content = content)
}
