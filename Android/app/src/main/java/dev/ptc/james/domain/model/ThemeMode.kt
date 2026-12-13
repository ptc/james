package dev.ptc.james.domain.model

/**
 * Darstellungsmodus der App: folgt dem System, oder wird fest auf hell/dunkel gestellt.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /** Schlüssel für die Persistenz (DataStore). */
    val key: String
        get() = name.lowercase()

    companion object {
        /** Parst den Persistenz-Schlüssel; unbekannt/leer fällt auf SYSTEM zurück. */
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}
