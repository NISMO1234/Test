package com.example.episodenamer.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

object FileRenamer {

    fun listFolderFiles(context: Context, treeUri: Uri): List<Pair<String, Uri>> {
        val result = mutableListOf<Pair<String, Uri>>()
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    if (idIdx < 0 || nameIdx < 0) continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    result += name to docUri
                }
            }
        }
        return result
    }

    fun buildPhysicalTargetName(originalName: String, generatedNewName: String): String {
        val dot = originalName.lastIndexOf('.')
        if (dot <= 0 || dot == originalName.lastIndex) return generatedNewName
        val ext = originalName.substring(dot + 1)
        if (ext.isBlank() || ext.length > 6) return generatedNewName
        val suffix = ".$ext"
        return if (generatedNewName.endsWith(suffix, ignoreCase = true)) {
            generatedNewName
        } else {
            "$generatedNewName$suffix"
        }
    }

    fun renameUri(context: Context, uri: Uri, targetName: String): Result<Uri> = runCatching {
        DocumentsContract.renameDocument(context.contentResolver, uri, targetName)
            ?: error("Rename failed")
    }
}
