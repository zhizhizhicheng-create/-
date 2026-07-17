package com.q2511.walletassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amountCents: Long,
    val categoryId: Long? = null,
    val merchant: String? = null,
    val note: String? = null,
    val occurredAtMillis: Long,
    val source: String,
    val includeInBudget: Boolean = true,
    val createdAtMillis: Long = occurredAtMillis,
    val updatedAtMillis: Long = occurredAtMillis,
    val notificationFingerprint: String? = null
)
