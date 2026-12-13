package dev.ptc.james.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import dev.ptc.james.domain.model.ThemeMode

// Material-3-Farbschemata (Light + Dark). Die Paletten folgen den Material-Design-Richtlinien;
// eigene Brand-Farben können hier zentral angepasst werden.
private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()

@Composable
fun JamesTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
