package dev.ptc.james.domain.scan

import dev.ptc.james.domain.model.FileEntry

/**
 * Port (Interface) für das Scannen eines Ordners – die konkrete Implementierung
 * liegt in der Data-Schicht (Storage Access Framework). So bleibt die Domain testbar.
 */
interface FolderScanner {

    /**
     * Scannt den Root-Ordner rekursiv und liefert alle gefundenen Dateien.
     *
     * @param rootPath absoluter Pfad des Root-Ordners.
     * @param skipDirPaths Pfade der Ordner, die NICHT betreten werden sollen
     *                     (z. B. Ordner, die bereits einem Chip als Ziel zugewiesen sind).
     */
    suspend fun scan(rootPath: String, skipDirPaths: Set<String> = emptySet()): List<FileEntry>
}
