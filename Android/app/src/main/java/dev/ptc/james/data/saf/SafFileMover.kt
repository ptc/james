package dev.ptc.james.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import dev.ptc.james.domain.move.PlannedMove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

/**
 * Führt geplante Verschiebungen über das Storage Access Framework aus.
 *
 * Pro Datei wird im Zielordner ein neues Dokument mit dem geplanten Namen angelegt,
 * der Inhalt per Stream kopiert und danach die Quelldatei gelöscht.
 */
class SafFileMover(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    /**
     * Verschiebt alle [moves] vom Root-Ordner in den Zielordner.
     *
     * @param rootUri Tree-Uri des Root-Ordners.
     * @param targetUri Tree-Uri des Zielordners.
     * @param onProgress wird nach jeder Datei aufgerufen (done, total).
     */
    suspend fun moveAll(
        rootUri: String,
        targetUri: String,
        moves: List<PlannedMove>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        val rootTreeUri = Uri.parse(rootUri)
        val targetTreeUri = Uri.parse(targetUri)
        val targetDocId = DocumentsContract.getTreeDocumentId(targetTreeUri)
        val targetChildrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(targetTreeUri, targetDocId)

        moves.forEachIndexed { index, move ->
            val sourceUri = resolveDocumentUri(rootTreeUri, move.sourceRelativePath)
                ?: error("Quelldatei nicht gefunden: ${move.sourceRelativePath}")

            // Zieldokument anlegen (Display-Name = geplanter Dateiname inkl. ggf. Counter)
            val mime = mimeTypeOf(move.targetFileName)
            val newDocUri = DocumentsContract.createDocument(
                resolver, targetChildrenUri, mime, move.targetFileName
            ) ?: error("Zieldokument konnte nicht angelegt werden: ${move.targetFileName}")

            // Inhalt kopieren
            resolver.openInputStream(sourceUri).use { input: InputStream? ->
                resolver.openOutputStream(newDocUri).use { output: OutputStream? ->
                    checkNotNull(input) { "Kein InputStream für $sourceUri" }
                    checkNotNull(output) { "Kein OutputStream für $newDocUri" }
                    input.copyTo(output)
                }
            }

            // Quelle löschen – erst nach erfolgreichem Kopieren
            DocumentsContract.deleteDocument(resolver, sourceUri)

            onProgress(index + 1, moves.size)
        }
    }

    /**
     * Löst einen Pfad relativ zum Root-Ordner in ein Document-Uri auf,
     * indem der Pfad segmentweise über DISPLAY_NAME nachverfolgt wird.
     */
    private fun resolveDocumentUri(treeUri: Uri, relativePath: String): Uri? {
        var docId = DocumentsContract.getTreeDocumentId(treeUri)
        val segments = relativePath.split('/')
        for (segment in segments) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            val selection = DocumentsContract.Document.COLUMN_DISPLAY_NAME + " = ?"
            resolver.query(childrenUri, projection, selection, arrayOf(segment), null)?.use { cursor ->
                if (!cursor.moveToNext()) return null
                docId = cursor.getString(0)
            } ?: return null
        }
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    }

    /** Ermittelt den MIME-Typ anhand der Endung (Fallback: application/octet-stream). */
    private fun mimeTypeOf(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
    }
}
