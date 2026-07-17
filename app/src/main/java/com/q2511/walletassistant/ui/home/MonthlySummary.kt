package com.q2511.walletassistant.ui.home

import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.data.local.daysInMonth
import com.q2511.walletassistant.data.local.monthMillisRange

/**
 * 单分类消费汇总。
 */
data class CategorySummary(
    val categoryId: Long?,
    val categoryName: String,
    val colorHex: String,
    /** 该分类本月消费总额（分） */
    val spentCents: Long,
    /** 该分类本月交易笔数 */
    val transactionCount: Int,
    /** 该分类占本月总消费的百分比（0.0～1.0） */
    val percentOfTotal: Float,
    /** 该分类的预算上限（分），未设置则为 null */
    val budgetLimitCents: Long? = null,
    /** 预算使用进度（0.0～1.0），未设置预算则为 null */
    val budgetProgress: Float? = null
)

/**
 * 月度消费总结。
 */
data class MonthlySummary(
    /** 月份，格式 "yyyy-MM" */
    val month: String,
    /** 本月总消费（分） */
    val totalSpentCents: Long,
    /** 本月交易总笔数 */
    val transactionCount: Int,
    /** 有消费的分类数 */
    val categoryCount: Int,
    /** 日均消费（分） */
    val averageDailySpentCents: Long,
    /** 本月天数 */
    val daysInMonth: Int,
    /** 按消费金额降序排列的各分类汇总 */
    val categorySummaries: List<CategorySummary>
)

/**
 * 从原始数据构建月度消费总结。
 *
 * @param month 月份，格式 "yyyy-MM"
 * @param transactions 全部交易记录
 * @param budgets 指定月份的预算记录
 * @param categories 全部分类
 */
fun buildMonthlySummary(
    month: String,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    categories: List<CategoryEntity>
): MonthlySummary {
    val range = monthMillisRange(month)
    val daysInMonth = daysInMonth(month)

    // 过滤出本月交易
    val monthTxs = if (range == null) {
        emptyList()
    } else {
        transactions.filter { tx ->
            tx.occurredAtMillis >= range.startMillis &&
                tx.occurredAtMillis < range.endMillis
        }
    }

    val totalSpentCents = monthTxs.sumOf { it.amountCents }
    val transactionCount = monthTxs.size
    val averageDailySpentCents = if (daysInMonth > 0) totalSpentCents / daysInMonth else 0

    // 按分类汇总
    val grouped = monthTxs.groupBy { it.categoryId }
    val budgetMap = budgets.associateBy { it.categoryId }

    val categorySummaries = categories.map { cat ->
        val txs = grouped[cat.id] ?: emptyList()
        val spent = txs.sumOf { it.amountCents }
        val budget = budgetMap[cat.id]
        CategorySummary(
            categoryId = cat.id,
            categoryName = cat.name,
            colorHex = cat.colorHex,
            spentCents = spent,
            transactionCount = txs.size,
            percentOfTotal = if (totalSpentCents > 0) spent.toFloat() / totalSpentCents else 0f,
            budgetLimitCents = budget?.amountCents,
            budgetProgress = budget?.let { b ->
                if (b.amountCents > 0) spent.toFloat() / b.amountCents else 0f
            }
        )
    }
        .filter { it.spentCents > 0 || it.budgetLimitCents != null }
        .sortedByDescending { it.spentCents }

    return MonthlySummary(
        month = month,
        totalSpentCents = totalSpentCents,
        transactionCount = transactionCount,
        categoryCount = categorySummaries.count { it.spentCents > 0 },
        averageDailySpentCents = averageDailySpentCents,
        daysInMonth = daysInMonth,
        categorySummaries = categorySummaries
    )
}
