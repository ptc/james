package dev.ptc.james.domain.repository

import dev.ptc.james.domain.model.FolderAssignment

/**
 * Port für die Persistenz von Root-Ordner und Chip-Zuweisungen.
 * Konkrete Implementierung in der Data-Schicht (DataStore).
 */
interface AssignmentRepository {

    /** Liefert die gespeicherte Tree-Uri des Root-Ordners oder null, falls noch keine gesetzt ist. */
    suspend fun getRootUri(): String?

    /** Speichert die Tree-Uri des Root-Ordners. */
    suspend fun setRootUri(uri: String)

    /** Liefert alle gespeicherten Chip→Ordner-Zuweisungen. */
    suspend fun getAssignments(): List<FolderAssignment>

    /** Ersetzt alle Chip→Ordner-Zuweisungen. */
    suspend fun setAssignments(assignments: List<FolderAssignment>)
}
