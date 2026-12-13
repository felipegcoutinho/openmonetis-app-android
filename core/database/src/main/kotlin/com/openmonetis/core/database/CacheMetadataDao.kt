package com.openmonetis.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CacheMetadataDao {
    @Query("SELECT * FROM cache_metadata WHERE cache_key = :cacheKey LIMIT 1")
    suspend fun findByKey(cacheKey: String): CacheMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CacheMetadataEntity)

    @Query("DELETE FROM cache_metadata")
    suspend fun clearAll()
}
