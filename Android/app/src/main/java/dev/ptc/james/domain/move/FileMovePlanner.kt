package dev.ptc.james.domain.move

import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.model.FolderAssignment

/**
 * Ein geplanter Verschiebevorgang: eine Datei landet unter einem (ggf. angepassten) Namen im Zielordner.
 *
 * @param sourceRelativePath Pfad der Quelldatei relativ zum Root-Ordner.
 * @param targetFileName Dateiname im Zielordner (mit Counter-Suffix bei Konflikt, z. B. "foto_1.jpg").
 */
data class PlannedMove(
    val sourceRelativePath: String,
    val targetFileName: String
)

/**
 * Reine Planungslogik für den „Run“ – ohne Android-Abhängigkeit, damit unit-testbar.
 */

/**
 * Liefert die Teilmenge der Dateien, deren Endung in [assignment] zugewiesen ist.
 * Dateien ohne zugewiesene Endung bleiben liegen.
 */
fun filesForAssignment(files: List<FileEntry>, assignment: FolderAssignment): List<FileEntry> =
    files.filter { it.extension in assignment.extensions }

/**
 * Plant die Verschiebung der [files] in einen Zielordner, dessen bereits vorhandene
 * Dateinamen in [existingTargetNames] stehen.
 *
 * Konfliktregel: existiert der gewünschte Name bereits im Zielordner oder wurde bereits
 * in diesem Lauf vergeben, wird vor der Endung ein Counter eingefügt:
 * "foto.jpg" -> "foto_1.jpg" -> "foto_2.jpg" usw.
 * Dateien ohne Endung bekommen den Counter angehängt: "README" -> "README_1".
 */
fun planMoves(files: List<FileEntry>, existingTargetNames: Set<String>): List<PlannedMove> {
    val usedNames = existingTargetNames.toMutableSet()
    return files.map { file ->
        val name = file.relativePath.substringAfterLast('/')
        val base = name.substringBeforeLast('.', missingDelimiterValue = name)
        val ext = name.substringAfterLast('.', missingDelimiterValue = "")
        var candidate = name
        var counter = 0
        while (candidate in usedNames) {
            counter++
            candidate = if (ext.isEmpty()) "${base}_$counter" else "${base}_$counter.$ext"
        }
        usedNames += candidate
        PlannedMove(sourceRelativePath = file.relativePath, targetFileName = candidate)
    }
}
