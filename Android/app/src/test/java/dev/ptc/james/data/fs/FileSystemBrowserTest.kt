package dev.ptc.james.data.fs

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit-Tests für [FileSystemBrowser] auf temporärem Dateisystem.
 */
class FileSystemBrowserTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val browser = FileSystemBrowser()

    @Test
    fun `listDirs liefert nur Ordner alphabetisch`() = runBlocking {
        val root = temp.newFolder("root")
        File(root, "Bilder").mkdir()
        File(root, "audio").mkdir()
        File(root, "datei.txt").writeText("x") // Datei darf nicht auftauchen

        val dirs = browser.listDirs(root.absolutePath)

        assertEquals(listOf("audio", "Bilder"), dirs.map { it.name })
    }

    @Test
    fun `createDir legt Ordner an und ist idempotent`() = runBlocking {
        val root = temp.newFolder("root")
        val path = browser.createDir(root.absolutePath, "Neu")
        assertNotNull(path)
        assertTrue(File(path!!).isDirectory)
        // erneutes Anlegen schlägt nicht fehl (Ordner existiert bereits)
        assertEquals(path, browser.createDir(root.absolutePath, "Neu"))
    }

    @Test
    fun `countFiles zaehlt nur direkt enthaltene Dateien`() = runBlocking {
        val root = temp.newFolder("root")
        File(root, "a.txt").writeText("x")
        File(root, "b.jpg").writeText("x")
        File(root, "sub").mkdir()
        File(root, "sub/c.txt").writeText("x") // rekursiv nicht mitzählen

        assertEquals(2, browser.countFiles(root.absolutePath))
        assertEquals(1, browser.countFiles(File(root, "sub").absolutePath))
    }

    @Test
    fun `listFiles liefert Dateien mit Name und Groesse`() = runBlocking {
        val root = temp.newFolder("root")
        File(root, "a.txt").writeText("abcde") // 5 Bytes
        File(root, "b.jpg").writeText("xy")    // 2 Bytes
        File(root, "sub").mkdir()              // Ordner darf nicht auftauchen

        val files = browser.listFiles(root.absolutePath)

        assertEquals(2, files.size)
        val a = files.first { it.name == "a.txt" }
        assertEquals(5L, a.sizeBytes)
    }
}
