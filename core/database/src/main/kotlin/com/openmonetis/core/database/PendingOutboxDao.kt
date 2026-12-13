package com.openmonetis.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingOutboxDao {
    @Query("SELECT * FROM pending_outbox ORDER BY created_at_epoch_ms ASC")
    fun observeAll(): Flow<List<PendingOutboxEntity>>

    @Query("SELECT * FROM pending_outbox ORDER BY created_at_epoch_ms ASC")
    suspend fun listAll(): List<PendingOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PendingOutboxEntity)

    @Query("DELETE FROM pending_outbox WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE pending_outbox SET attempt_count = attempt_count + 1, last_error = :error WHERE id = :id")
    suspend fun recordFailure(id: String, error: String?)

    @Query("DELETE FROM pending_outbox")
    suspend fun clearAll()
}
