package com.q2511.walletassistant.ui.home

import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.data.local.monthMillisRange
import com.q2511.walletassistant.ui.budget.BudgetProgressItem

data class HomeOverview(
    val month: String,
    val totalSpentCents: Long,
    val keyBudgets: List<BudgetProgressItem>
)

fun buildHomeOverview(
    month: String,
    transactions: List<TransactionEntity>,
    budgetProgressItems: List<BudgetProgressItem>
): HomeOverview {
    val range = monthMillisRange(month)
    val totalSpentCents = if (range == null) {
        0
    } else {
        transactions
            .filter { transaction ->
                transaction.occurredAtMillis >= range.startMillis &&
                    transaction.occurredAtMillis < range.endMillis
            }
            .sumOf { it.amountCents }
    }

    return HomeOverview(
        month = month,
        totalSpentCents = totalSpentCents,
        keyBudgets = budgetProgressItems
            .sortedByDescending { it.progress }
            .take(3)
    )
}
