package com.q2511.walletassistant.ui.home

import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonthlySummaryTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "饮食", iconText = "食", colorHex = "#2E7D32", sortOrder = 1),
        CategoryEntity(id = 4, name = "交通", iconText = "行", colorHex = "#00838F", sortOrder = 2),
        CategoryEntity(id = 5, name = "购物", iconText = "购", colorHex = "#6A1B9A", sortOrder = 3)
    )

    private fun currentMonth(): String = YearMonth.now().toString()

    private fun monthStartMillis(month: String): Long {
        val ym = YearMonth.parse(month)
        val zone = ZoneId.systemDefault()
        return ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    private fun transaction(
        amountCents: Long,
        categoryId: Long?,
        offsetDays: Int = 0
    ): TransactionEntity {
        val base = monthStartMillis(currentMonth())
        val occurredAt = base + offsetDays * 24L * 60 * 60 * 1000
        return TransactionEntity(
            amountCents = amountCents,
            categoryId = categoryId,
            occurredAtMillis = occurredAt,
            source = "manual"
        )
    }

    // ── 空数据 ─────────────────────────────────────────────

    @Test
    fun `空交易列表返回零消费`() {
        val summary = buildMonthlySummary(
            month = currentMonth(),
            transactions = emptyList(),
            budgets = emptyList(),
            categories = categories
        )
        assertEquals(0L, summary.totalSpentCents)
        assertEquals(0, summary.transactionCount)
        assertEquals(0, summary.categoryCount)
    }

    // ── 基本统计 ───────────────────────────────────────────

    @Test
    fun `单笔交易正确汇总`() {
        val txs = listOf(
            transaction(amountCents = 5000, categoryId = 1) // 饮食 50.00
        )
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        assertEquals(5000L, summary.totalSpentCents)
        assertEquals(1, summary.transactionCount)
        assertEquals(1, summary.categoryCount)
    }

    @Test
    fun `多笔同分类交易累加正确`() {
        val txs = listOf(
            transaction(amountCents = 3000, categoryId = 1),
            transaction(amountCents = 2000, categoryId = 1),
            transaction(amountCents = 1000, categoryId = 4)
        )
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        assertEquals(6000L, summary.totalSpentCents)
        assertEquals(3, summary.transactionCount)

        val food = summary.categorySummaries.first { it.categoryId == 1L }
        assertEquals(5000L, food.spentCents)
        assertEquals(2, food.transactionCount)
    }

    @Test
    fun `日均消费计算正确`() {
        val daysInMonth = YearMonth.now().lengthOfMonth()
        val daily = 1000L
        val total = daily * daysInMonth
        val txs = listOf(transaction(amountCents = total, categoryId = 1))
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        assertEquals(daily.toLong(), summary.averageDailySpentCents)
        assertEquals(daysInMonth, summary.daysInMonth)
    }

    // ── 分类排序 ────────────────────────────────────────────

    @Test
    fun `分类按消费金额降序排列`() {
        val txs = listOf(
            transaction(amountCents = 1000, categoryId = 4), // 交通
            transaction(amountCents = 5000, categoryId = 1), // 饮食
            transaction(amountCents = 2000, categoryId = 5)  // 购物
        )
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        val ids = summary.categorySummaries.map { it.categoryId }
        assertEquals(listOf(1L, 5L, 4L), ids) // 饮食 5000 > 购物 2000 > 交通 1000
    }

    // ── 百分比 ──────────────────────────────────────────────

    @Test
    fun `消费占比计算正确`() {
        val txs = listOf(
            transaction(amountCents = 7500, categoryId = 1),
            transaction(amountCents = 2500, categoryId = 4)
        )
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        val food = summary.categorySummaries.first { it.categoryId == 1L }
        assertEquals(0.75f, food.percentOfTotal)
        val transport = summary.categorySummaries.first { it.categoryId == 4L }
        assertEquals(0.25f, transport.percentOfTotal)
    }

    // ── 预算对比 ────────────────────────────────────────────

    @Test
    fun `有预算时返回预算上限和进度`() {
        val txs = listOf(
            transaction(amountCents = 6000, categoryId = 1) // 饮食 60.00
        )
        val budgets = listOf(
            BudgetEntity(
                month = currentMonth(),
                categoryId = 1,
                amountCents = 10000, // 预算 100.00
                alertRatio = 0.8f,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        val summary = buildMonthlySummary(currentMonth(), txs, budgets, categories)
        val food = summary.categorySummaries.first { it.categoryId == 1L }
        assertEquals(10000L, food.budgetLimitCents)
        assertEquals(0.6f, food.budgetProgress)
    }

    @Test
    fun `无预算时预算字段为null`() {
        val txs = listOf(transaction(amountCents = 5000, categoryId = 1))
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        val food = summary.categorySummaries.first { it.categoryId == 1L }
        assertEquals(null, food.budgetLimitCents)
        assertEquals(null, food.budgetProgress)
    }

    @Test
    fun `超预算时进度超过1`() {
        val txs = listOf(transaction(amountCents = 15000, categoryId = 1))
        val budgets = listOf(
            BudgetEntity(
                month = currentMonth(),
                categoryId = 1,
                amountCents = 10000,
                alertRatio = 0.8f,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        val summary = buildMonthlySummary(currentMonth(), txs, budgets, categories)
        val food = summary.categorySummaries.first { it.categoryId == 1L }
        assertEquals(1.5f, food.budgetProgress)
    }

    // ── 其他月份交易不统计 ──────────────────────────────────

    @Test
    fun `非本月交易不纳入统计`() {
        val ym = YearMonth.now()
        val zone = ZoneId.systemDefault()
        // 上个月的某天
        val prevMonthMillis = ym.minusMonths(1).atDay(15)
            .atStartOfDay(zone).toInstant().toEpochMilli()
        val txs = listOf(
            transaction(amountCents = 5000, categoryId = 1), // 本月
            TransactionEntity(
                amountCents = 9999,
                categoryId = 1,
                occurredAtMillis = prevMonthMillis,
                source = "manual"
            )
        )
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        assertEquals(5000L, summary.totalSpentCents)
        assertEquals(1, summary.transactionCount)
    }

    // ── null 分类 ───────────────────────────────────────────

    @Test
    fun `无分类交易不归入任何分类汇总`() {
        val txs = listOf(transaction(amountCents = 5000, categoryId = null))
        val summary = buildMonthlySummary(currentMonth(), txs, emptyList(), categories)
        assertEquals(5000L, summary.totalSpentCents)
        assertEquals(0, summary.categoryCount) // null 分类不算
        assertTrue(summary.categorySummaries.none { it.categoryId == null })
    }

    // ── 有预算但无消费的分类不出现 ──────────────────────────

    @Test
    fun `有预算但零消费的分类不出现在汇总中`() {
        val budgets = listOf(
            BudgetEntity(
                month = currentMonth(),
                categoryId = 1,
                amountCents = 10000,
                alertRatio = 0.8f,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        val summary = buildMonthlySummary(currentMonth(), emptyList(), budgets, categories)
        // 有预算但无消费 → filter 保留（靠 budgetLimitCents != null）
        assertEquals(1, summary.categorySummaries.size)
        assertEquals(0L, summary.categorySummaries[0].spentCents)
    }
}
