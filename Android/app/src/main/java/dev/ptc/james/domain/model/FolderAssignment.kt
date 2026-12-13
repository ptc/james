package dev.ptc.james.domain.model

/**
 * Zuweisung von Endungs-Chips zu einem Zielordner (n:1).
 *
 * Der Nutzer kann mehrere Endungen auswählen und ihnen gemeinsam einen Ordner zuweisen;
 * beim Run werden alle Dateien dieser Endungen in diesen Ordner verschoben.
 *
 * @param targetFolderPath absoluter Dateisystem-Pfad des Zielordners (z. B. "/storage/emulated/0/Download/Audio").
 * @param extensions Menge der zugewiesenen Endungen in Kleinbuchstaben ohne Punkt (z. B. {"mp3", "flac"}).
 */
data class FolderAssignment(
    val targetFolderPath: String,
    val extensions: Set<String>
)
