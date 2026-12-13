package dev.ptc.james.data.saf

import android.net.Uri
import android.provider.DocumentsContract

/**
 * Hilfsfunktionen für SAF-URIs.
 */

/**
 * Wandelt eine Tree-Uri (content://.../tree/X) in die zugehörige Document-Uri
 * (content://.../tree/X/document/X) um – so können zugewiesene Zielordner mit den
 * beim Scan besuchten Ordnern verglichen werden.
 */
fun treeUriToDocumentUri(treeUri: String): String {
    val tree = Uri.parse(treeUri)
    return DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)).toString()
}
