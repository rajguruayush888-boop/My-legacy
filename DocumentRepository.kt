package com.mylegacy.app.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class DocumentRepository(
    private val context: Context,
    private val dao: LegacyDocumentDao
) {
    val documents: Flow<List<LegacyDocument>> = dao.observeDocuments()

    suspend fun importUri(uri: Uri, category: String): Long {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val name = queryDisplayName(resolver, uri) ?: "document_${System.currentTimeMillis()}"
        val uid = currentUid() ?: "local"
        val id = dao.insert(
            LegacyDocument(
                ownerUid = uid,
                displayName = name,
                mimeType = mime,
                category = category,
                localUri = uri.toString(),
                uploadState = if (currentUid() == null) "LOCAL — SIGN IN TO BACK UP" else "PENDING"
            )
        )
        if (currentUid() != null) upload(id)
        return id
    }

    suspend fun upload(id: Long) {
        val user = currentUser() ?: return
        if (FirebaseApp.getApps(context).isEmpty()) return
        val document = dao.getById(id) ?: return
        try {
            val safeName = document.displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val path = "users/${user.uid}/documents/${document.id}_$safeName"
            val ref = FirebaseStorage.getInstance().reference.child(path)
            ref.putFile(Uri.parse(document.localUri)).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            dao.updateUpload(id, user.uid, path, downloadUrl, "BACKED UP")
        } catch (error: Exception) {
            dao.updateUpload(id, user.uid, null, null, "UPLOAD FAILED — RETRY")
            throw error
        }
    }

    suspend fun uploadPending() {
        if (currentUser() == null) return
        dao.pendingUploadIds().forEach { id ->
            try { upload(id) } catch (_: Exception) {
                // Failed uploads remain in Room and can be retried from the vault.
            }
        }
    }

    private fun currentUser() =
        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance().currentUser else null

    private fun currentUid() = currentUser()?.uid

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }
}
