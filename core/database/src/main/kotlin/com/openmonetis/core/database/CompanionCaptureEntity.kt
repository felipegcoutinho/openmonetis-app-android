package com.openmonetis.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "companion_captures")
data class CompanionCaptureEntity(
    @PrimaryKey
    @ColumnInfo(name = "client_id")
    val clientId: String,
    @ColumnInfo(name = "source_app")
    val sourceApp: String,
    @ColumnInfo(name = "source_app_name")
    val sourceAppName: String?,
    @ColumnInfo(name = "original_title")
    val originalTitle: String?,
    @ColumnInfo(name = "original_text")
    val originalText: String,
    @ColumnInfo(name = "notification_timestamp")
    val notificationTimestamp: String,
    @ColumnInfo(name = "parsed_name")
    val parsedName: String?,
    @ColumnInfo(name = "parsed_amount")
    val parsedAmount: Double?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "attempt_count")
    val attemptCount: Int = 0,
    @ColumnInfo(name = "last_error")
    val lastError: String? = null,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "sent_at_epoch_ms")
    val sentAtEpochMs: Long? = null,
)
