package dev.ptc.james.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.scan.FolderScanner
import dev.ptc.james.domain.util.fileExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scannt einen Ordner über das Storage Access Framework (SAF).
 *
 * Der Scan ist rekursiv: Unterordner werden mit durchsucht, es sei denn, ihr
 * Document-Uri ist in [skipDirUris] – das sind die Ordner, die bereits einem
 * Endungs-Chip als Ziel zugewiesen wurden (die sollen nicht mit aufgeräumt werden).
 */
class SafFolderScanner(private val context: Context) : FolderScanner {

    private val resolver: ContentResolver get() = context.contentResolver

    override suspend fun scan(rootUri: String, skipDirUris: Set<String>): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val rootTreeUri = Uri.parse(rootUri)
            val rootDocId = DocumentsContract.getTreeDocumentId(rootTreeUri)
            val result = mutableListOf<FileEntry>()
            walk(rootTreeUri, rootDocId, relativeDir = "", skipDirUris, result)
            result
        }

    /**
     * Durchläuft den Ordnerbaum rekursiv (Tiefensuche).
     *
     * @param treeUri Tree-Uri des Root-Ordners (bleibt über die Rekursion konstant).
     * @param dirDocId Document-Id des aktuell besuchten Ordners.
     * @param relativeDir Bisheriger Pfad relativ zum Root (für [FileEntry.relativePath]).
     */
    private fun walk(
        treeUri: Uri,
        dirDocId: String,
        relativeDir: String,
        skipDirUris: Set<String>,
        out: MutableList<FileEntry>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0)
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2)
                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    // Zugewiesene Zielordner werden nicht betreten
                    if (childUri.toString() in skipDirUris) continue
                    walk(treeUri, docId, relativeDir + name + "/", skipDirUris, out)
                } else {
                    val relativePath = relativeDir + name
                    out += FileEntry(relativePath = relativePath, extension = name.fileExtension())
                }
            }
        }
    }
}
