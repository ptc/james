package dev.ptc.james.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Unit-Tests für [toIsoDate].
 */
class FileDatesTest {

    @Test
    fun `Millis werden als yyyy-MM-dd formatiert`() {
        // Zeitzone fixieren, damit der Test überall gleich läuft
        val tz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2024-05-17 12:00:00 UTC
            val millis = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                .parse("2024-05-17 12:00:00")!!.time
            assertEquals("2024-05-17", millis.toIsoDate())
        } finally {
            TimeZone.setDefault(tz)
        }
    }

    @Test
    fun `Format ist immer 10 Zeichen und beginnt mit 4-stelligem Jahr`() {
        val s = 0L.toIsoDate()
        assertTrue(s.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
