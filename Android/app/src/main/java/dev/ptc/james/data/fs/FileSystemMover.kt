package dev.ptc.james.data.fs

import dev.ptc.james.domain.move.PlannedMove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Führt geplante Verschiebungen direkt auf dem Dateisystem aus.
 *
 * Pro Datei wird zuerst `renameTo` versucht (schnell, innerhalb desselben Volumes);
 * klappt das nicht (z. B. anderes Volume), wird per Stream kopiert und danach die
 * Quelldatei gelöscht.
 */
class FileSystemMover {

    /**
     * Verschiebt alle [moves] vom Root-Ordner in den Zielordner.
     *
     * @param onProgress wird nach jeder Datei aufgerufen (done, total).
     */
    suspend fun moveAll(
        rootPath: String,
        targetPath: String,
        moves: List<PlannedMove>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        val root = File(rootPath)
        val targetDir = File(targetPath)
        targetDir.mkdirs()
        moves.forEachIndexed { index, move ->
            val source = File(root, move.sourceRelativePath)
            val destination = File(targetDir, move.targetFileName)
            check(source.exists()) { "Quelldatei fehlt: ${move.sourceRelativePath}" }
            if (!source.renameTo(destination)) {
                source.inputStream().use { input ->
                    destination.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                source.delete()
            }
            onProgress(index + 1, moves.size)
        }
    }

    /** Liefert die vorhandenen Datei-/Ordnernamen im Zielordner (für die Konflikt-Erkennung). */
    suspend fun listTargetNames(targetPath: String): Set<String> = withContext(Dispatchers.IO) {
        File(targetPath).list()?.toSet() ?: emptySet()
    }
}
