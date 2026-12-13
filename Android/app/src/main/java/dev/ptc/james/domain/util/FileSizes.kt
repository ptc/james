package dev.ptc.james.domain.util

import java.util.Locale

/**
 * Formatiert eine Byte-Anzahl menschenlesbar (z. B. "1,4 MB") – reine Funktion, unit-testbar.
 */
fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unit = 0
    while (value >= 1024 && unit < units.size - 1) {
        value /= 1024.0
        unit++
    }
    return String.format(Locale.US, "%.1f %s", value, units[unit])
}
