package dev.ptc.james.data.fs

import dev.ptc.james.domain.move.planMoves
import dev.ptc.james.domain.model.FileEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit-Tests für [FileSystemMover] – echtes Verschieben auf temporären Verzeichnissen.
 */
class FileSystemMoverTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val mover = FileSystemMover()

    @Test
    fun `Dateien werden verschoben und Quelle wird entfernt`() = runBlocking {
        val root = temp.newFolder("root")
        val target = temp.newFolder("ziel")
        File(root, "a.txt").writeText("eins")
        File(root, "sub").mkdir()
        File(root, "sub/b.txt").writeText("zwei")

        val files = listOf(FileEntry("a.txt", "txt"), FileEntry("sub/b.txt", "txt"))
        val moves = planMoves(files, mover.listTargetNames(target.absolutePath))
        mover.moveAll(root.absolutePath, target.absolutePath, moves)

        assertTrue(File(target, "a.txt").exists())
        assertTrue(File(target, "b.txt").exists())
        assertEquals("eins", File(target, "a.txt").readText())
        assertFalse(File(root, "a.txt").exists())
        assertFalse(File(root, "sub/b.txt").exists())
    }

    @Test
    fun `Namenskonflikt im Zielordner wird umbenannt`() = runBlocking {
        val root = temp.newFolder("root")
        val target = temp.newFolder("ziel")
        File(root, "foto.jpg").writeText("neu")
        File(target, "foto.jpg").writeText("alt")

        val moves = planMoves(listOf(FileEntry("foto.jpg", "jpg")), mover.listTargetNames(target.absolutePath))
        mover.moveAll(root.absolutePath, target.absolutePath, moves)

        assertEquals("alt", File(target, "foto.jpg").readText())   // Original bleibt
        assertEquals("neu", File(target, "foto_1.jpg").readText())  // Neue Datei mit Counter
        assertFalse(File(root, "foto.jpg").exists())
    }
}
