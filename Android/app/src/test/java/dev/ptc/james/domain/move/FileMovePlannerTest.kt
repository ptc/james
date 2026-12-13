package dev.ptc.james.domain.move

import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.model.FolderAssignment
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für die Konflikt-Logik beim Verschieben ([planMoves], [filesForAssignment]).
 */
class FileMovePlannerTest {

    @Test
    fun `ohne Konflikt bleibt der Dateiname erhalten`() {
        val moves = planMoves(listOf(FileEntry("a/foto.jpg", "jpg")), existingTargetNames = emptySet())
        assertEquals(listOf(PlannedMove("a/foto.jpg", "foto.jpg")), moves)
    }

    @Test
    fun `Konflikt mit vorhandener Datei im Zielordner ergibt Counter vor der Endung`() {
        val moves = planMoves(
            listOf(FileEntry("foto.jpg", "jpg")),
            existingTargetNames = setOf("foto.jpg")
        )
        assertEquals(listOf(PlannedMove("foto.jpg", "foto_1.jpg")), moves)
    }

    @Test
    fun `mehrfache Konflikte zaehlen hoch`() {
        val moves = planMoves(
            listOf(FileEntry("foto.jpg", "jpg")),
            existingTargetNames = setOf("foto.jpg", "foto_1.jpg", "foto_2.jpg")
        )
        assertEquals(listOf(PlannedMove("foto.jpg", "foto_3.jpg")), moves)
    }

    @Test
    fun `Konflikte innerhalb des selben Laufs werden mitgezaehlt`() {
        val moves = planMoves(
            listOf(FileEntry("a/d.txt", "txt"), FileEntry("b/d.txt", "txt"), FileEntry("c/d.txt", "txt")),
            existingTargetNames = emptySet()
        )
        assertEquals(
            listOf(
                PlannedMove("a/d.txt", "d.txt"),
                PlannedMove("b/d.txt", "d_1.txt"),
                PlannedMove("c/d.txt", "d_2.txt")
            ),
            moves
        )
    }

    @Test
    fun `Datei ohne Endung bekommt Counter ohne Punkt`() {
        val moves = planMoves(
            listOf(FileEntry("README", "")),
            existingTargetNames = setOf("README")
        )
        assertEquals(listOf(PlannedMove("README", "README_1")), moves)
    }

    @Test
    fun `Erstellungsdatum wird als Praefix vorangestellt`() {
        val moves = planMoves(
            listOf(FileEntry("a/foto.jpg", "jpg", createdDate = "2024-05-01")),
            existingTargetNames = emptySet()
        )
        assertEquals(listOf(PlannedMove("a/foto.jpg", "2024-05-01_foto.jpg")), moves)
    }

    @Test
    fun `Praefix plus Konflikt zaehlt den Counter nach dem Praefix`() {
        val moves = planMoves(
            listOf(FileEntry("foto.jpg", "jpg", createdDate = "2024-05-01")),
            existingTargetNames = setOf("2024-05-01_foto.jpg")
        )
        assertEquals(listOf(PlannedMove("foto.jpg", "2024-05-01_foto_1.jpg")), moves)
    }

    @Test
    fun `Datei ohne Datum behaelt alten Namen`() {
        val moves = planMoves(
            listOf(FileEntry("foto.jpg", "jpg")),
            existingTargetNames = emptySet()
        )
        assertEquals(listOf(PlannedMove("foto.jpg", "foto.jpg")), moves)
    }

    @Test
    fun `filesForAssignment filtert nur zugewiesene Endungen`() {
        val files = listOf(
            FileEntry("a.mp3", "mp3"),
            FileEntry("b.pdf", "pdf"),
            FileEntry("c.flac", "flac")
        )
        val assignment = FolderAssignment("content://ziel", setOf("mp3", "flac"))
        assertEquals(
            listOf(FileEntry("a.mp3", "mp3"), FileEntry("c.flac", "flac")),
            filesForAssignment(files, assignment)
        )
    }
}
