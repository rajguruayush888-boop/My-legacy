package com.mylegacy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "legacy_entries")
data class LegacyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUid: String = "local",
    val title: String,
    val description: String = "",
    val category: String,
    val createdAt: Long = System.currentTimeMillis(),
    val progress: Int = 0,
    val attachmentUri: String? = null,
    val cloudSynced: Boolean = false
)
