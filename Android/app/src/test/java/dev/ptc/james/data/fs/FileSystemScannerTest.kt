package dev.ptc.james.data.fs

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit-Tests für [FileSystemScanner] – laufen auf der JVM mit echtem temporärem Dateisystem.
 */
class FileSystemScannerTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val scanner = FileSystemScanner()

    @Test
    fun `scan findet Dateien rekursiv mit korrekten Endungen`() = runBlocking {
        val root = temp.newFolder("root")
        File(root, "a.mp3").writeText("x")
        File(root, "sub").mkdir()
        File(root, "sub/b.PDF").writeText("x")
        File(root, "sub/deep").mkdir()
        File(root, "sub/deep/c.jpg").writeText("x")
        File(root, "README").writeText("x")

        val result = scanner.scan(root.absolutePath).map { it.relativePath to it.extension }.toSet()

        assertEquals(
            setOf(
                "a.mp3" to "mp3",
                "sub/b.PDF" to "pdf",
                "sub/deep/c.jpg" to "jpg",
                "README" to ""
            ),
            result
        )
    }

    @Test
    fun `zugewiesene Zielordner werden ausgespart`() = runBlocking {
        val root = temp.newFolder("root")
        File(root, "a.mp3").writeText("x")
        val target = File(root, "Audio").apply { mkdir() }
        File(target, "alt.mp3").writeText("x") // liegt bereits im Zielordner

        val result = scanner.scan(root.absolutePath, skipDirPaths = setOf(target.absolutePath))

        assertEquals(listOf("a.mp3"), result.map { it.relativePath })
    }

    @Test
    fun `leerer Ordner ergibt leere Liste`() = runBlocking {
        val root = temp.newFolder("leer")
        assertTrue(scanner.scan(root.absolutePath).isEmpty())
    }
}
