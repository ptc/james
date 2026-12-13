package dev.ptc.james.domain.util

/**
 * Hilfsfunktionen rund um Dateinamen – bewusst als reine Funktionen ohne Android-Abhängigkeit,
 * damit sie sich einfach unit-testen lassen.
 */

/**
 * Liefert die Endung eines Dateinamens in Kleinbuchstaben ohne führenden Punkt.
 *
 * Beispiele:
 * - "Foto.JPG"   -> "jpg"
 * - "archive.tar.gz" -> "gz"
 * - "README"     -> "" (keine Endung)
 * - ".gitignore" -> "" (Punkt am Anfang zählt nicht als Endung)
 * - "name."      -> "" (Punkt am Ende zählt nicht als Endung)
 */
fun String.fileExtension(): String {
    val name = substringAfterLast('/') // Pfadanteile interessieren nicht
    val dot = name.lastIndexOf('.')
    // dot <= 0 => kein Punkt oder Punkt am Anfang (versteckte Datei) => keine Endung
    // dot == name.length - 1 => Punkt am Ende => keine Endung
    return if (dot <= 0 || dot == name.length - 1) "" else name.substring(dot + 1).lowercase()
}
