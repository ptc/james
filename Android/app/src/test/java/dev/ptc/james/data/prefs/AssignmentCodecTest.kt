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
            FolderAssignment("content://com.android.externalstorage.documents/tree/primary%3ADownload%2FAudio", setOf("mp3", "flac")),
            FolderAssignment("content://com.android.externalstorage.documents/tree/primary%3ADownload%2FDocs", setOf("pdf"))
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
    fun `Uri mit Sonderzeichen bleibt erhalten`() {
        val uri = "content://x/tree/a%3Ab?query=1&x=2"
        val list = listOf(FolderAssignment(uri, setOf("jpg")))
        assertEquals(list, AssignmentCodec.decode(AssignmentCodec.encode(list)))
    }
}
