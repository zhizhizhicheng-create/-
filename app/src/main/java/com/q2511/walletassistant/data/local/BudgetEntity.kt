package com.q2511.walletassistant.data.local

import androidx.room.Entity

@Entity(
    tableName = "budgets",
    primaryKeys = ["month", "categoryId"]
)
data class BudgetEntity(
    val month: String,
    val categoryId: Long,
    val amountCents: Long,
    val alertRatio: Float = 0.8f,
    val rolloverEnabled: Boolean = false,
    val updatedAtMillis: Long
)
