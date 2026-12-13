package dev.ptc.james.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Material-3-Farbschema (Light). Die Palette folgt den Material-Design-Richtlinien;
// eigene Brand-Farben können hier zentral angepasst werden.
private val LightColors = lightColorScheme()

@Composable
fun JamesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
