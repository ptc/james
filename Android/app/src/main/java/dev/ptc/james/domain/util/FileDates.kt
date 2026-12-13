package dev.ptc.james.domain.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Datums-Hilfen – reine Funktionen, unit-testbar.
 */

/** Formatiert einen Zeitstempel (Millis) als "yyyy-MM-dd" in der lokalen Zeitzone. */
fun Long.toIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(this))
