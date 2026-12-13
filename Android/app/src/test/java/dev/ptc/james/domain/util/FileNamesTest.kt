package dev.ptc.james.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für [fileExtension] – reine JVM-Tests, kein Android-Framework nötig.
 */
class FileNamesTest {

    @Test
    fun `einfache Endung wird klein geschrieben`() {
        assertEquals("jpg", "Foto.JPG".fileExtension())
        assertEquals("pdf", "dokument.pdf".fileExtension())
    }

    @Test
    fun `nur letzte Endung zaehlt bei Mehrfachendung`() {
        assertEquals("gz", "archive.tar.gz".fileExtension())
    }

    @Test
    fun `Datei ohne Endung ergibt leeren String`() {
        assertEquals("", "README".fileExtension())
    }

    @Test
    fun `versteckte Datei ohne Endung ergibt leeren String`() {
        assertEquals("", ".gitignore".fileExtension())
    }

    @Test
    fun `Punkt am Ende ergibt leeren String`() {
        assertEquals("", "name.".fileExtension())
    }

    @Test
    fun `Pfadanteile werden ignoriert`() {
        assertEquals("png", "sub/dir/bild.PNG".fileExtension())
    }
}
