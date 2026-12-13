package dev.ptc.james.domain.model

/**
 * Eine einzelne Datei, die beim Scan gefunden wurde.
 *
 * @param relativePath Pfad der Datei relativ zum Root-Ordner (z. B. "sub/dir/foto.jpg").
 *                     Beimrekursivem Scan können Dateien also auch aus Unterordnern stammen.
 * @param extension Dateiendung in Kleinbuchstaben ohne Punkt (z. B. "jpg").
 *                  Dateien ohne Endung haben den leeren String "".
 */
data class FileEntry(
    val relativePath: String,
    val extension: String
)
