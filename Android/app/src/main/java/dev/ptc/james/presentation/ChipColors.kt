package dev.ptc.james.presentation

import androidx.compose.ui.graphics.Color

/**
 * Ordnet jeder Endung deterministisch eine Farbe aus einer Material-Palette zu,
 * damit Chips bunt und unterscheidbar sind (gleiche Endung = gleiche Farbe).
 */
private val PALETTE = listOf(
    Color(0xFFEF5350), // Rot
    Color(0xFFEC407A), // Pink
    Color(0xFFAB47BC), // Lila
    Color(0xFF7E57C2), // Deep Purple
    Color(0xFF5C6BC0), // Indigo
    Color(0xFF42A5F5), // Blau
    Color(0xFF29B6F6), // Hellblau
    Color(0xFF26A69A), // Teal
    Color(0xFF66BB6A), // Grün
    Color(0xFFFFA726), // Orange
    Color(0xFF8D6E63), // Braun
    Color(0xFF78909C)  // Blaugrau
)

/** Liefert die Farbe für eine Endung (deterministisch über den Hash der Endung). */
fun colorForExtension(extension: String): Color {
    val hash = extension.hashCode()
    return PALETTE[(hash % PALETTE.size + PALETTE.size) % PALETTE.size]
}
