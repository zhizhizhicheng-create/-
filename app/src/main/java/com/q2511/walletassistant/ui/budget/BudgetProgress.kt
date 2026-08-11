package com.q2511.walletassistant.ui.budget

import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.data.local.monthMillisRange

data class BudgetProgressItem(
    val categoryId: Long,
    val categoryName: String,
    val budgetCents: Long,
    val spentCents: Long
) {
    val remainingCents: Long = budgetCents - spentCents
    val progress: Float = if (budgetCents <= 0) 0f else spentCents.toFloat() / budgetCents
    val percentText: String = if (budgetCents <= 0) {
        "0%"
    } else {
        "${(progress * 100).toInt()}%"
    }
}

fun buildBudgetProgressItems(
    month: String,
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity> = DefaultCategories.items
): List<BudgetProgressItem> {
    val range = monthMillisRange(month) ?: return emptyList()
    return budgets.map { budget ->
        val spentCents = transactions
            .filter { transaction ->
                transaction.includeInBudget &&
                    transaction.categoryId == budget.categoryId &&
                    transaction.occurredAtMillis >= range.startMillis &&
                    transaction.occurredAtMillis < range.endMillis
            }
            .sumOf { it.amountCents }
        BudgetProgressItem(
            categoryId = budget.categoryId,
            categoryName = categoryNameOf(budget.categoryId, categories),
            budgetCents = budget.amountCents,
            spentCents = spentCents
        )
    }
}

private fun categoryNameOf(categoryId: Long, categories: List<CategoryEntity>): String {
    return categories
        .firstOrNull { it.id == categoryId }
        ?.name
        ?: "未分类"
}
