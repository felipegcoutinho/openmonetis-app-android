package com.openmonetis.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedSnapshotDao {
    @Query("SELECT * FROM cached_snapshots WHERE cache_key = :cacheKey LIMIT 1")
    suspend fun findByKey(cacheKey: String): CachedSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedSnapshotEntity)

    @Query("DELETE FROM cached_snapshots WHERE cache_key = :cacheKey")
    suspend fun deleteByKey(cacheKey: String)

    @Query("DELETE FROM cached_snapshots")
    suspend fun clearAll()
}
