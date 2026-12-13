package dev.ptc.james.data.fs

import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.scan.FolderScanner
import dev.ptc.james.domain.util.fileExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Scannt einen Ordner direkt über das Dateisystem (java.io.File) – rekursiv.
 *
 * Ordner, die einem Chip als Ziel zugewiesen sind, werden nicht betreten
 * (Vergleich über kanonische Pfade, damit Symlinks/„..“ nicht täuschen).
 * Erfordert die Berechtigung „Zugriff auf alle Dateien" (MANAGE_EXTERNAL_STORAGE).
 */
class FileSystemScanner : FolderScanner {

    override suspend fun scan(rootPath: String, skipDirPaths: Set<String>): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val root = File(rootPath)
            val skip = skipDirPaths.map { File(it).canonicalPath }.toSet()
            val result = mutableListOf<FileEntry>()
            walk(root, relativeDir = "", skip, result)
            result
        }

    private fun walk(dir: File, relativeDir: String, skip: Set<String>, out: MutableList<FileEntry>) {
        if (dir.canonicalPath in skip) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                walk(child, relativeDir + child.name + "/", skip, out)
            } else if (child.name == JamesConfigFile.FILE_NAME) {
                // Konfigurationsdatei nie als Datei/Chip zählen
            } else {
                out += FileEntry(
                    relativePath = relativeDir + child.name,
                    extension = child.name.fileExtension(),
                    createdDate = child.readCreatedDateIso()
                )
            }
        }
    }
}
