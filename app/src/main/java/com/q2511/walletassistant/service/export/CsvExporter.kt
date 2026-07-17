package com.q2511.walletassistant.service.export

import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.transactions.formatAmountYuan
import com.q2511.walletassistant.ui.transactions.formatTransactionTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 将交易记录列表导出为 CSV 格式字符串（RFC 4180）。
 *
 * 列顺序：
 * 1. 日期（yyyy-MM-dd HH:mm）
 * 2. 金额（元，保留两位小数）
 * 3. 分类
 * 4. 商户
 * 5. 备注
 * 6. 来源
 */
object CsvExporter {

    private val HEADER = listOf("日期", "金额(元)", "分类", "商户", "备注", "来源")

    /**
     * 将交易列表导出为 CSV 字符串。
     *
     * @param transactions 交易记录列表（已按期望顺序排列）
     * @param categoryNames categoryId 到 categoryName 的映射，用于解析分类列
     * @return CSV 格式字符串，包含表头行
     */
    fun export(
        transactions: List<TransactionEntity>,
        categoryNames: Map<Long, String>
    ): String {
        val sb = StringBuilder()
        sb.appendLine(HEADER.joinToString(",") { csvEscape(it) })

        transactions.forEach { tx ->
            val row = listOf(
                formatTransactionTime(tx.occurredAtMillis),
                formatAmountYuan(tx.amountCents),
                tx.categoryId?.let { categoryNames[it] } ?: "",
                tx.merchant ?: "",
                tx.note ?: "",
                tx.source
            )
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }

        return sb.toString()
    }

    /**
     * 对单个 CSV 字段进行转义。
     *
     * 如果字段包含逗号、双引号或换行符，则用双引号包裹，
     * 字段内的双引号用两个双引号（""）转义。
     */
    internal fun csvEscape(field: String): String {
        if (field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            return "\"${field.replace("\"", "\"\"")}\""
        }
        return field
    }
}
