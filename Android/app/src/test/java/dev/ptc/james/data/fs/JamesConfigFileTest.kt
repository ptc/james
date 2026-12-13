package dev.ptc.james.data.fs

import dev.ptc.james.domain.model.FolderAssignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Unit-Tests für die `.james`-Konfigurationsdatei (Trenner `;`, eine Zeile pro Zuweisung).
 */
class JamesConfigFileTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `encode und decode sind rundreise-fest`() {
        val assignments = listOf(
            FolderAssignment("/storage/emulated/0/Download/Bilder", setOf("jpg", "png")),
            FolderAssignment("/storage/emulated/0/Download/Doks", setOf("pdf"))
        )
        val encoded = JamesConfigFile.encode(assignments)
        assertTrue(encoded.contains(";"))
        assertEquals(assignments, JamesConfigFile.decode(encoded))
    }

    @Test
    fun `decode ignoriert kaputte zeilen`() {
        val raw = "/a/b;jpg\nkaputte-zeile-ohne-trenner\n/x/y;\n"
        assertEquals(listOf(FolderAssignment("/a/b", setOf("jpg"))), JamesConfigFile.decode(raw))
    }

    @Test
    fun `read liefert null wenn keine datei existiert`() {
        assertNull(JamesConfigFile.read(temp.root.absolutePath))
    }

    @Test
    fun `write und read ueber dateisystem`() {
        val root = temp.newFolder("root").absolutePath
        val assignments = listOf(FolderAssignment("$root/Bilder", setOf("jpg")))
        JamesConfigFile.write(root, assignments)
        assertTrue(java.io.File(root, ".james").isFile)
        assertEquals(assignments, JamesConfigFile.read(root))
    }
}
