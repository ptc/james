package dev.ptc.james.data.fs

import dev.ptc.james.domain.model.FolderAssignment
import java.io.File

/**
 * Die `.james`-Datei im Root-Ordner: menschenlesbares Backup aller Chip→Ordner-Zuweisungen.
 * Format: eine Zeile pro Zuweisung – `<Zielpfad>;<end1,end2,...>`.
 * Wird beim Start/Root-Wechsel eingelesen (App-Verlust → Konfiguration wiederherstellbar)
 * und bei jeder Änderung neu geschrieben. Der Scanner überspringt diese Datei.
 */
object JamesConfigFile {

    const val FILE_NAME = ".james"

    /** Serialisiert Zuweisungen ins Dateiformat. */
    fun encode(assignments: List<FolderAssignment>): String =
        assignments.joinToString("\n") { a ->
            a.targetFolderPath + ";" + a.extensions.sorted().joinToString(",")
        } + "\n"

    /** Parst das Dateiformat zurück (robust gegen kaputte Zeilen). */
    fun decode(raw: String?): List<FolderAssignment> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val idx = line.indexOf(';')
            if (idx <= 0) return@mapNotNull null
            val path = line.substring(0, idx)
            val extensions = line.substring(idx + 1).split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (extensions.isEmpty()) null else FolderAssignment(path, extensions)
        }.toList()
    }

    /** Lädt die Zuweisungen aus `<root>/.james`, falls vorhanden. */
    fun read(rootPath: String): List<FolderAssignment>? {
        val file = File(rootPath, FILE_NAME)
        if (!file.isFile) return null
        return decode(file.readText())
    }

    /** Schreibt die Zuweisungen nach `<root>/.james`. */
    fun write(rootPath: String, assignments: List<FolderAssignment>) {
        File(rootPath, FILE_NAME).writeText(encode(assignments))
    }
}
