package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_tables WHERE tableKey = :key LIMIT 1")
    suspend fun getTable(key: String): CachedTableEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTable(entity: CachedTableEntity)

    @Query("DELETE FROM cached_tables WHERE tableKey != 'event_gallery' AND tableKey != 'public_notices'")
    suspend fun clearPortalCache()

    @Query("SELECT * FROM pending_mutations ORDER BY createdAtMs ASC")
    suspend fun getPendingMutations(): List<PendingMutationEntity>

    @Query("SELECT COUNT(*) FROM pending_mutations")
    suspend fun pendingCount(): Int

    @Insert
    suspend fun enqueueMutation(mutation: PendingMutationEntity)

    @Query("DELETE FROM pending_mutations WHERE id = :id")
    suspend fun deleteMutation(id: Long)
}
