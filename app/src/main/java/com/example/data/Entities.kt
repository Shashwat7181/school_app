package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_tables")
data class CachedTableEntity(
    @PrimaryKey val tableKey: String,
    val payloadJson: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "pending_mutations")
data class PendingMutationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableName: String,
    val method: String, // INSERT, UPSERT, PATCH, DELETE
    val filterQuery: String = "",
    val onConflict: String = "",
    val bodyJson: String,
    val createdAtMs: Long,
)
