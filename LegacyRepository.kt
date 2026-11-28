package com.mylegacy.app.data

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mylegacy.app.AppContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class LegacyRepository(private val dao: LegacyDao) {
    val entries: Flow<List<LegacyEntry>> = dao.observeAll()

    suspend fun add(entry: LegacyEntry) {
        val firebaseReady = FirebaseApp.getApps(AppContext.context).isNotEmpty()
        val uid = if (firebaseReady) FirebaseAuth.getInstance().currentUser?.uid ?: "local" else "local"
        dao.insert(entry.copy(ownerUid = uid, cloudSynced = false))
        syncPending()
    }

    suspend fun syncPending() {
        if (FirebaseApp.getApps(AppContext.context).isEmpty()) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val firestore = FirebaseFirestore.getInstance()
        dao.pendingSync().forEach { entry ->
            try {
                val payload = hashMapOf(
                    "title" to entry.title,
                    "description" to entry.description,
                    "category" to entry.category,
                    "createdAt" to entry.createdAt,
                    "progress" to entry.progress,
                    "attachmentUri" to entry.attachmentUri
                )
                firestore.collection("users").document(user.uid)
                    .collection("entries").document(entry.id.toString())
                    .set(payload).await()
                dao.markSynced(entry.id)
            } catch (_: Exception) {
                // Keep the local copy pending; retry on the next sync.
            }
        }
    }
}
