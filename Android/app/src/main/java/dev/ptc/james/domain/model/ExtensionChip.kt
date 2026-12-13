package dev.ptc.james.domain.model

/**
 * Ein Chip in der Übersicht: steht für genau eine Dateiendung.
 *
 * Es gibt bewusst keine automatische Gruppierung in Kategorien (z. B. „Audio“);
 * der Nutzer gruppiert manuell, indem er mehrere Chips auswählt und einem Ordner zuweist.
 *
 * @param extension Endung in Kleinbuchstaben ohne Punkt (z. B. "mp3"). Leer = Dateien ohne Endung.
 * @param fileCount Anzahl der gefundenen Dateien mit dieser Endung.
 */
data class ExtensionChip(
    val extension: String,
    val fileCount: Int
)
