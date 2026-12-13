package dev.ptc.james.data.prefs

import dev.ptc.james.domain.model.FolderAssignment
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für den AssignmentCodec (Round-Trip und Sonderfälle).
 */
class AssignmentCodecTest {

    @Test
    fun `Round-Trip mit mehreren Zuweisungen und mehreren Endungen`() {
        val original = listOf(
            FolderAssignment("/storage/emulated/0/Download/Audio", setOf("mp3", "flac")),
            FolderAssignment("/storage/emulated/0/Download/Docs", setOf("pdf"))
        )
        assertEquals(original, AssignmentCodec.decode(AssignmentCodec.encode(original)))
    }

    @Test
    fun `leere Liste wird zu leerem String`() {
        assertEquals("", AssignmentCodec.encode(emptyList()))
    }

    @Test
    fun `null und leerer String decodieren zu leerer Liste`() {
        assertEquals(emptyList<Any>(), AssignmentCodec.decode(null))
        assertEquals(emptyList<Any>(), AssignmentCodec.decode(""))
    }

    @Test
    fun `Pfad mit Sonderzeichen bleibt erhalten`() {
        val path = "/storage/emulated/0/Mein Ordner (privat)/äöü"
        val list = listOf(FolderAssignment(path, setOf("jpg")))
        assertEquals(list, AssignmentCodec.decode(AssignmentCodec.encode(list)))
    }
}
