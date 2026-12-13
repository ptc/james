package dev.ptc.james.domain.model

/**
 * Eine Datei innerhalb eines (aufgeklappten) Ordners in der Ordnerliste.
 */
data class FolderFileInfo(
    val name: String,
    val sizeBytes: Long
)
