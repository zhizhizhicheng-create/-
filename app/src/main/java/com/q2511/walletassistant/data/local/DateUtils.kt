package com.q2511.walletassistant.data.local

import java.time.YearMonth
import java.time.ZoneId

/**
 * 表示某月第一天的 00:00:00 到次月第一天 00:00:00 的毫秒范围（半开区间）。
 */
data class MonthMillisRange(
    val startMillis: Long,
    val endMillis: Long
)

/**
 * 将 "yyyy-MM" 格式的月份字符串转换为该月的时间范围。
 * 返回 null 表示解析失败（月份格式错误或无效）。
 */
fun monthMillisRange(month: String): MonthMillisRange? {
    return runCatching {
        val yearMonth = YearMonth.parse(month)
        val zoneId = ZoneId.systemDefault()
        val start = yearMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        MonthMillisRange(startMillis = start, endMillis = end)
    }.getOrNull()
}

/**
 * 返回指定月份的天数（28-31）。
 * 解析失败时默认返回 30。
 */
fun daysInMonth(month: String): Int {
    return runCatching {
        YearMonth.parse(month).lengthOfMonth()
    }.getOrDefault(30)
}
