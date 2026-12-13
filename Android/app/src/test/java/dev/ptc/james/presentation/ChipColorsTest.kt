package dev.ptc.james.presentation

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Unit-Tests für die Chip-Farbzuordnung.
 */
class ChipColorsTest {

    @Test
    fun `gleiche Endung ergibt immer gleiche Farbe`() {
        assertEquals(colorForExtension("mp3"), colorForExtension("mp3"))
    }

    @Test
    fun `Farbe ist deckend und nicht Schwarz`() {
        val c = colorForExtension("pdf")
        assertEquals(1f, c.alpha) // voll deckend
        assertNotEquals(Color.Black, c)
    }

    @Test
    fun `leere Endung bekommt auch eine Farbe`() {
        assertEquals(colorForExtension(""), colorForExtension(""))
    }
}
