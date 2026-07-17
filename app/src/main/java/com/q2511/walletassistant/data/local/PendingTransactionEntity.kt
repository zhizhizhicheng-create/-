package com.q2511.walletassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_transactions")
data class PendingTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val channel: String,
    val amountCents: Long,
    val merchant: String?,
    val rawTitle: String?,
    val rawText: String?,
    val notificationPostTimeMillis: Long,
    val createdAtMillis: Long,
    val isResolved: Boolean = false,
    val orderNumber: String? = null
)
