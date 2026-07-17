package com.q2511.walletassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_debug_records")
data class NotificationDebugRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val channel: String?,
    val resultType: String,
    val reason: String,
    val amountCents: Long?,
    val merchant: String?,
    val orderNumber: String?,
    val rawTitle: String?,
    val rawText: String?,
    val createdAtMillis: Long
)
