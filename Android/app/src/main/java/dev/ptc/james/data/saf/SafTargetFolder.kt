package dev.ptc.james.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Liest die vorhandenen Dateinamen eines Zielordners – nötig für die Konflikt-Erkennung
 * beim Planen der Verschiebungen ([dev.ptc.james.domain.move.planMoves]).
 */
class SafTargetFolder(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    /**
     * Liefert die Menge aller DISPLAY_NAMEs (Dateien und Ordner) im Zielordner.
     */
    suspend fun listChildNames(targetUri: String): Set<String> = withContext(Dispatchers.IO) {
        val treeUri = Uri.parse(targetUri)
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val names = mutableSetOf<String>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                cursor.getString(0)?.let { names += it }
            }
        }
        names
    }
}
