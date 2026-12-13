package dev.ptc.james.domain.scan

import dev.ptc.james.domain.model.ExtensionChip
import dev.ptc.james.domain.model.FileEntry

/**
 * Gruppiert gescannte Dateien nach Endung zu Chips – reine Domain-Logik ohne Android-Abhängigkeit.
 */

/**
 * Wandelt die gescannten Dateien in eine Liste von [ExtensionChip]s um.
 *
 * Sortierung: häufigste Endung zuerst, bei Gleichstand alphabetisch.
 * Dateien ohne Endung erscheinen als Chip mit leerem [ExtensionChip.extension].
 */
fun groupByExtension(files: List<FileEntry>): List<ExtensionChip> {
    return files
        .groupingBy { it.extension }
        .eachCount()
        .map { (extension, count) -> ExtensionChip(extension = extension, fileCount = count) }
        .sortedWith(compareByDescending<ExtensionChip> { it.fileCount }.thenBy { it.extension })
}
