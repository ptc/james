package dev.ptc.james.domain.scan

import dev.ptc.james.domain.model.FileEntry
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für [groupByExtension].
 */
class ExtensionGrouperTest {

    @Test
    fun `Chips werden nach Endung gruppiert und mit Anzahl versehen`() {
        val files = listOf(
            FileEntry("a.mp3", "mp3"),
            FileEntry("sub/b.mp3", "mp3"),
            FileEntry("c.pdf", "pdf")
        )
        val chips = groupByExtension(files)
        assertEquals(2, chips.size)
        assertEquals("mp3", chips[0].extension)
        assertEquals(2, chips[0].fileCount)
        assertEquals("pdf", chips[1].extension)
        assertEquals(1, chips[1].fileCount)
    }

    @Test
    fun `Sortierung ist absteigend nach Anzahl dann alphabetisch`() {
        val files = listOf(
            FileEntry("a.pdf", "pdf"),
            FileEntry("b.jpg", "jpg"),
            FileEntry("c.jpg", "jpg"),
            FileEntry("d.mp3", "mp3"),
            FileEntry("e.mp3", "mp3"),
            FileEntry("f.pdf", "pdf")
        )
        val chips = groupByExtension(files)
        assertEquals(listOf("jpg", "mp3", "pdf"), chips.map { it.extension })
    }

    @Test
    fun `Dateien ohne Endung erscheinen als Chip mit leerer Endung`() {
        val chips = groupByExtension(listOf(FileEntry("README", "")))
        assertEquals(1, chips.size)
        assertEquals("", chips[0].extension)
        assertEquals(1, chips[0].fileCount)
    }

    @Test
    fun `Leere DateiListe ergibt leere Chip-Liste`() {
        assertEquals(emptyList<Any>(), groupByExtension(emptyList()))
    }
}
