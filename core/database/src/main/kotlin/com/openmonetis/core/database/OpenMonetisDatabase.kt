package com.openmonetis.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CacheMetadataEntity::class,
        CachedSnapshotEntity::class,
        PendingOutboxEntity::class,
        CompanionCaptureEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class OpenMonetisDatabase : RoomDatabase() {
    abstract fun cacheMetadataDao(): CacheMetadataDao
    abstract fun cachedSnapshotDao(): CachedSnapshotDao
    abstract fun pendingOutboxDao(): PendingOutboxDao
    abstract fun companionCaptureDao(): CompanionCaptureDao

    companion object {
        private const val DATABASE_NAME = "openmonetis_cache.db"

        fun create(context: Context): OpenMonetisDatabase = Room.databaseBuilder(
            context.applicationContext,
            OpenMonetisDatabase::class.java,
            DATABASE_NAME,
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
