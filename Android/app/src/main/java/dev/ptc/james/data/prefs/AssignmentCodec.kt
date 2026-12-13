package dev.ptc.james.data.prefs

import dev.ptc.james.domain.model.FolderAssignment

/**
 * Reiner (Android-freier) Codec, der Zuweisungen in einen String serialisiert.
 * Als Trenner dienen Steuerzeichen, die in content://-Uris nicht vorkommen können,
 * sodass die Codierung kollisionsfrei ist.
 */
object AssignmentCodec {

    private const val SEP_ASSIGNMENT = '' // trennt einzelne Zuweisungen
    private const val SEP_FIELD = ''       // trennt Uri und Endungen innerhalb einer Zuweisung
    private const val SEP_EXTENSION = ''   // trennt Endungen innerhalb einer Zuweisung

    fun encode(assignments: List<FolderAssignment>): String =
        assignments.joinToString(SEP_ASSIGNMENT.toString()) { a ->
            a.targetFolderUri + SEP_FIELD + a.extensions.joinToString(SEP_EXTENSION.toString())
        }

    fun decode(raw: String?): List<FolderAssignment> {
        if (raw.isNullOrEmpty()) return emptyList()
        return raw.split(SEP_ASSIGNMENT).mapNotNull { entry ->
            val parts = entry.split(SEP_FIELD, limit = 2)
            if (parts.size != 2 || parts[0].isEmpty()) return@mapNotNull null
            val extensions = parts[1].split(SEP_EXTENSION).filter { it.isNotEmpty() }.toSet()
            FolderAssignment(targetFolderUri = parts[0], extensions = extensions)
        }
    }
}
