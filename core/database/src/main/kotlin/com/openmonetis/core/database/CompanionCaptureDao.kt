package com.openmonetis.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanionCaptureDao {
    @Query("SELECT * FROM companion_captures ORDER BY created_at_epoch_ms DESC LIMIT :limit")
    fun observeRecent(limit: Int = 25): Flow<List<CompanionCaptureEntity>>

    @Query("SELECT COUNT(*) FROM companion_captures WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM companion_captures WHERE status = 'SENT'")
    fun observeSentCount(): Flow<Int>

    @Query("SELECT * FROM companion_captures WHERE status = 'PENDING' ORDER BY created_at_epoch_ms ASC LIMIT :limit")
    suspend fun listPending(limit: Int = 50): List<CompanionCaptureEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CompanionCaptureEntity): Long

    @Query("UPDATE companion_captures SET status = 'SENT', sent_at_epoch_ms = :sentAtEpochMs, last_error = NULL WHERE client_id = :clientId")
    suspend fun markSent(clientId: String, sentAtEpochMs: Long)

    @Query("UPDATE companion_captures SET status = :status, attempt_count = attempt_count + 1, last_error = :error WHERE client_id = :clientId")
    suspend fun updateAttempt(clientId: String, status: String, error: String?)

    @Query("DELETE FROM companion_captures")
    suspend fun clearAll()
}
