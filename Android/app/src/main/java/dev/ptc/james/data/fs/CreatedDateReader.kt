package dev.ptc.james.data.fs

import dev.ptc.james.domain.util.toIsoDate
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.FileTime

/**
 * Liest das Erstellungsdatum einer Datei als "yyyy-MM-dd".
 *
 * Primär wird das echte Creation-Time-Attribut (NIO basic:creationTime) verwendet;
 * falls das Dateisystem keines liefert, Fallback auf die letzte Änderung (lastModified).
 */
fun File.readCreatedDateIso(): String = try {
    val creationTime = Files.getAttribute(toPath(), "basic:creationTime") as? FileTime
    (creationTime?.toMillis() ?: lastModified()).toIsoDate()
} catch (_: Exception) {
    runCatching { lastModified().toIsoDate() }.getOrDefault("")
}
