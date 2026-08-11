package com.q2511.walletassistant.ui.budget

import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetProgressTest {
    @Test
    fun buildBudgetProgressItems_calculatesSpentRemainingAndProgress() {
        val monthStart = YearMonth.parse("2026-06")
            .atDay(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val progressItems = buildBudgetProgressItems(
            month = "2026-06",
            budgets = listOf(
                BudgetEntity(
                    month = "2026-06",
                    categoryId = 1,
                    amountCents = 150_000,
                    updatedAtMillis = monthStart
                )
            ),
            transactions = listOf(
                TransactionEntity(
                    amountCents = 25_000,
                    categoryId = 1,
                    occurredAtMillis = monthStart,
                    source = "manual"
                ),
                TransactionEntity(
                    amountCents = 10_000,
                    categoryId = 2,
                    occurredAtMillis = monthStart,
                    source = "manual"
                )
            )
        )

        val item = progressItems.first()

        assertEquals(25_000L, item.spentCents)
        assertEquals(125_000L, item.remainingCents)
        assertEquals(0.16f, item.progress, 0.01f)
        assertEquals("16%", item.percentText)
    }

    @Test
    fun buildBudgetProgressItems_usesCustomCategoryName() {
        val progressItems = buildBudgetProgressItems(
            month = "2026-06",
            budgets = listOf(
                BudgetEntity(
                    month = "2026-06",
                    categoryId = 11,
                    amountCents = 10_000,
                    updatedAtMillis = 0
                )
            ),
            transactions = emptyList(),
            categories = listOf(
                CategoryEntity(
                    id = 11,
                    name = "宠物",
                    iconText = "宠",
                    colorHex = "#007AFF",
                    sortOrder = 110,
                    isDefault = false
                )
            )
        )

        assertEquals("宠物", progressItems.single().categoryName)
    }
}
