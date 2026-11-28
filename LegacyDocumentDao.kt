package com.mylegacy.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LegacyDocumentDao {
    @Query("SELECT * FROM legacy_documents ORDER BY importedAt DESC")
    fun observeDocuments(): Flow<List<LegacyDocument>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: LegacyDocument): Long

    @Query("UPDATE legacy_documents SET ownerUid = :uid, cloudPath = :path, cloudUrl = :url, uploadState = :state WHERE id = :id")
    suspend fun updateUpload(id: Long, uid: String, path: String?, url: String?, state: String)

    @Query("UPDATE legacy_documents SET uploadState = 'PENDING' WHERE id = :id")
    suspend fun markPending(id: Long)

    @Query("SELECT * FROM legacy_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LegacyDocument?

    @Query("SELECT id FROM legacy_documents WHERE uploadState LIKE '%PENDING%' OR uploadState LIKE '%FAILED%'")
    suspend fun pendingUploadIds(): List<Long>
}
