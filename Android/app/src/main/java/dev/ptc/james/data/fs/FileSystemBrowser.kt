package dev.ptc.james.data.fs

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Dateisystem-Browser: listet Unterordner auf und legt neue Ordner an.
 * Basis für die Ordner-Auswahl und die Drop-Ziele im Hauptbildschirm.
 */
class FileSystemBrowser {

    /** Liefert die Unterordner eines Pfads (nur Verzeichnisse), alphabetisch sortiert. */
    suspend fun listDirs(path: String): List<File> = withContext(Dispatchers.IO) {
        File(path).listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    /** Legt einen neuen Ordner an. Liefert den Pfad des neuen Ordners oder null bei Fehler. */
    suspend fun createDir(parentPath: String, name: String): String? = withContext(Dispatchers.IO) {
        val dir = File(parentPath, name)
        if (dir.exists() || dir.mkdirs()) dir.absolutePath else null
    }

    /** Zählt die direkt in einem Ordner liegenden Dateien (nicht rekursiv). */
    suspend fun countFiles(path: String): Int = withContext(Dispatchers.IO) {
        File(path).listFiles()?.count { it.isFile } ?: 0
    }

    /** Listet die direkt in einem Ordner liegenden Dateien (nicht rekursiv), alphabetisch sortiert. */
    suspend fun listFiles(path: String): List<dev.ptc.james.domain.model.FolderFileInfo> = withContext(Dispatchers.IO) {
        File(path).listFiles()?.filter { it.isFile }
            ?.map { dev.ptc.james.domain.model.FolderFileInfo(it.name, it.length()) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }
}
