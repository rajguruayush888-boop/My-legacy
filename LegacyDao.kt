package com.mylegacy.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LegacyDao {
    @Query("SELECT * FROM legacy_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LegacyEntry>>

    @Query("SELECT * FROM legacy_entries WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun search(query: String): Flow<List<LegacyEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LegacyEntry): Long

    @Update
    suspend fun update(entry: LegacyEntry)

    @Delete
    suspend fun delete(entry: LegacyEntry)

    @Query("SELECT * FROM legacy_entries WHERE cloudSynced = 0")
    suspend fun pendingSync(): List<LegacyEntry>

    @Query("UPDATE legacy_entries SET cloudSynced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)
}
