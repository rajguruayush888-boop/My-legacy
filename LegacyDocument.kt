package com.mylegacy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "legacy_documents")
data class LegacyDocument(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUid: String = "local",
    val displayName: String,
    val mimeType: String,
    val category: String,
    val localUri: String,
    val importedAt: Long = System.currentTimeMillis(),
    val cloudPath: String? = null,
    val cloudUrl: String? = null,
    val uploadState: String = "LOCAL"
)
