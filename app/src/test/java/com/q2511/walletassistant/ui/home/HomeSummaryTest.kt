package com.q2511.walletassistant.ui.home

import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.budget.BudgetProgressItem
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSummaryTest {
    @Test
    fun buildHomeOverview_sumsCurrentMonthTransactionsAndKeepsTopBudgets() {
        val monthStart = YearMonth.parse("2026-06")
            .atDay(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val nextMonthStart = YearMonth.parse("2026-07")
            .atDay(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val overview = buildHomeOverview(
            month = "2026-06",
            transactions = listOf(
                TransactionEntity(
                    amountCents = 2_500,
                    categoryId = 1,
                    occurredAtMillis = monthStart,
                    source = "manual"
                ),
                TransactionEntity(
                    amountCents = 3_000,
                    categoryId = 2,
                    occurredAtMillis = monthStart,
                    source = "manual"
                ),
                TransactionEntity(
                    amountCents = 4_000,
                    categoryId = 1,
                    occurredAtMillis = nextMonthStart,
                    source = "manual"
                )
            ),
            budgetProgressItems = listOf(
                BudgetProgressItem(1, "饮食", 10_000, 5_000),
                BudgetProgressItem(2, "零食", 10_000, 8_000),
                BudgetProgressItem(3, "交通", 10_000, 1_000),
                BudgetProgressItem(4, "娱乐", 10_000, 9_000)
            )
        )

        assertEquals(5_500L, overview.totalSpentCents)
        assertEquals(listOf("娱乐", "零食", "饮食"), overview.keyBudgets.map { it.categoryName })
    }
}
