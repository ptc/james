package dev.ptc.james.domain.repository

import dev.ptc.james.domain.model.FolderAssignment
import dev.ptc.james.domain.model.ThemeMode

/**
 * Port für die Persistenz von Root-Ordner und Chip-Zuweisungen.
 * Konkrete Implementierung in der Data-Schicht (DataStore).
 */
interface AssignmentRepository {

    /** Liefert den gespeicherten Pfad des Root-Ordners oder null, falls noch keiner gesetzt ist. */
    suspend fun getRootPath(): String?

    /** Speichert den Pfad des Root-Ordners. */
    suspend fun setRootPath(path: String)

    /** Liefert alle gespeicherten Chip→Ordner-Zuweisungen. */
    suspend fun getAssignments(): List<FolderAssignment>

    /** Ersetzt alle Chip→Ordner-Zuweisungen. */
    suspend fun setAssignments(assignments: List<FolderAssignment>)

    /** Liefert den gespeicherten Darstellungsmodus (System/Hell/Dunkel). */
    suspend fun getThemeMode(): ThemeMode

    /** Speichert den Darstellungsmodus. */
    suspend fun setThemeMode(mode: ThemeMode)

    /** Liefert, ob die `.james`-Config-Datei im Root-Ordner geschrieben werden soll (Default: true). */
    suspend fun getJamesConfigEnabled(): Boolean

    /** Speichert die `.james`-Config-Einstellung. */
    suspend fun setJamesConfigEnabled(enabled: Boolean)
}
