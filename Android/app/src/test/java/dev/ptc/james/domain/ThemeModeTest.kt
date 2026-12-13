package dev.ptc.james.domain

import dev.ptc.james.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für [ThemeMode.fromKey] – Persistenz-Schlüssel parsen.
 */
class ThemeModeTest {

    @Test
    fun `bekannte Schluessel werden geparst`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
    }

    @Test
    fun `unbekannt oder null faellt auf SYSTEM zurueck`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("gibts-nicht"))
    }
}
