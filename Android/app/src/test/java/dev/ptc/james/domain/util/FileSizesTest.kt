package dev.ptc.james.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für [formatSize].
 */
class FileSizesTest {

    @Test
    fun `Bytes unter 1 KB bleiben Bytes`() {
        assertEquals("0 B", formatSize(0))
        assertEquals("512 B", formatSize(512))
    }

    @Test
    fun `Kilobyte und Megabyte werden formatiert`() {
        assertEquals("1.0 KB", formatSize(1024))
        assertEquals("1.5 KB", formatSize(1536))
        assertEquals("1.4 MB", formatSize(1_500_000))
    }

    @Test
    fun `Gigabyte werden erreicht`() {
        assertEquals("2.0 GB", formatSize(2L * 1024 * 1024 * 1024))
    }
}
