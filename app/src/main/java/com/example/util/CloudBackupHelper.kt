package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Saves NotiCap backups into a real nested folder `NotiCap/<UserName>/noticap_backup.json`
 * inside any directory chosen via Android's Storage Access Framework (`OpenDocumentTree`).
 * Compatible with Google Drive, TeraBox, Dropbox, OneDrive, Nextcloud, and local/SD storage
 * providers installed on the device — zero third-party SDK keys or mock endpoints required.
 */
object CloudBackupHelper {

    const val ROOT_FOLDER_NAME = "NotiCap"
    const val BACKUP_FILE_NAME = "noticap_backup.json"

    fun sanitizeFolderName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('_', '.')
            .take(40)
        return cleaned.ifBlank { "MyBackup" }
    }

    suspend fun saveBackupToTree(
        context: Context,
        treeUri: Uri,
        rawUserName: String,
        jsonPayload: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val userFolder = sanitizeFolderName(rawUserName)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

            val noticapDir = findOrCreateDirectory(resolver, treeUri, rootDocUri, ROOT_FOLDER_NAME)
                ?: error("Could not create NotiCap folder in selected storage")

            val userDir = findOrCreateDirectory(resolver, treeUri, noticapDir, userFolder)
                ?: error("Could not create $userFolder subfolder")

            val targetFile = findExistingFile(resolver, treeUri, userDir, BACKUP_FILE_NAME)
                ?: DocumentsContract.createDocument(resolver, userDir, "application/json", BACKUP_FILE_NAME)
                ?: error("Could not create backup file")

            resolver.openOutputStream(targetFile, "wt")?.use { out ->
                out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not write to backup file")

            "$ROOT_FOLDER_NAME/$userFolder/$BACKUP_FILE_NAME"
        }
    }

    private fun findOrCreateDirectory(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocUri: Uri,
        name: String,
    ): Uri? {
        val existing = findExistingChild(resolver, treeUri, parentDocUri, name, requireDir = true)
        if (existing != null) return existing
        return DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            name,
        )
    }

    private fun findExistingFile(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocUri: Uri,
        name: String,
    ): Uri? = findExistingChild(resolver, treeUri, parentDocUri, name, requireDir = false)

    private fun findExistingChild(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocUri: Uri,
        targetName: String,
        requireDir: Boolean,
    ): Uri? {
        val parentDocId = DocumentsContract.getDocumentId(parentDocUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        return runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val displayName = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    if (displayName.equals(targetName, ignoreCase = true) && isDir == requireDir) {
                        return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    }
                }
                null
            }
        }.getOrNull()
    }
}
