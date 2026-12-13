package dev.ptc.james.domain.model

/**
 * Zuweisung von Endungs-Chips zu einem Zielordner (n:1).
 *
 * Der Nutzer kann mehrere Endungen auswählen und ihnen gemeinsam einen Ordner zuweisen;
 * beim Run werden alle Dateien dieser Endungen in diesen Ordner verschoben.
 *
 * @param targetFolderUri SAF-Uri (content://...) des Zielordners.
 * @param extensions Menge der zugewiesenen Endungen in Kleinbuchstaben ohne Punkt (z. B. {"mp3", "flac"}).
 */
data class FolderAssignment(
    val targetFolderUri: String,
    val extensions: Set<String>
)
