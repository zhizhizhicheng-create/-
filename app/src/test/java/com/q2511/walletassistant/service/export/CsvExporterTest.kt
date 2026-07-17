package com.q2511.walletassistant.service.export

import com.q2511.walletassistant.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CsvExporterTest {

    private val categoryNames = mapOf(
        1L to "饮食",
        4L to "交通",
        5L to "购物"
    )

    // ── 基础导出 ────────────────────────────────────────────

    @Test
    fun `空列表返回仅有表头的 CSV`() {
        val csv = CsvExporter.export(emptyList(), emptyMap())
        val lines = csv.trim().lines()
        assertEquals(1, lines.size)
        assertEquals("日期,金额(元),分类,商户,备注,来源", lines[0])
    }

    @Test
    fun `单条交易导出正确`() {
        val tx = TransactionEntity(
            id = 1,
            amountCents = 2850,
            categoryId = 1,
            merchant = "瑞幸咖啡",
            note = "早餐",
            occurredAtMillis = 1718500000000L, // 2024-06-16 06:26:40 CST
            source = "manual"
        )
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val lines = csv.trim().lines()
        assertEquals(2, lines.size) // header + 1 row
        assertEquals("日期,金额(元),分类,商户,备注,来源", lines[0])

        val fields = lines[1].split(",")
        assertEquals(6, fields.size)
        assertEquals("28.50", fields[1])
        assertEquals("饮食", fields[2])
        assertEquals("瑞幸咖啡", fields[3])
        assertEquals("早餐", fields[4])
        assertEquals("manual", fields[5])
    }

    @Test
    fun `多条交易按传入顺序导出`() {
        val tx1 = transaction(amountCents = 1000, merchant = "商家A")
        val tx2 = transaction(amountCents = 2000, merchant = "商家B")
        val csv = CsvExporter.export(listOf(tx1, tx2), categoryNames)
        val lines = csv.trim().lines()
        assertEquals(3, lines.size)
        assertTrue(lines[1].contains("商家A"))
        assertTrue(lines[2].contains("商家B"))
    }

    // ── 分类解析 ────────────────────────────────────────────

    @Test
    fun `有分类时显示分类名`() {
        val tx = transaction(categoryId = 4)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("交通", fields[2])
    }

    @Test
    fun `无分类时显示空`() {
        val tx = transaction(categoryId = null)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("", fields[2])
    }

    @Test
    fun `分类 ID 不在映射中时显示空`() {
        val tx = transaction(categoryId = 999)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("", fields[2])
    }

    // ── null 字段处理 ──────────────────────────────────────

    @Test
    fun `商户为 null 时显示空`() {
        val tx = transaction(merchant = null)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("", fields[3]) // merchant column
    }

    @Test
    fun `备注为 null 时显示空`() {
        val tx = transaction(note = null)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("", fields[4]) // note column
    }

    // ── 金额格式 ────────────────────────────────────────────

    @Test
    fun `整数金额显示两位小数`() {
        val tx = transaction(amountCents = 10000) // 100.00 元
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("100.00", fields[1])
    }

    @Test
    fun `小数金额正确显示`() {
        val tx = transaction(amountCents = 50) // 0.50 元
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("0.50", fields[1])
    }

    @Test
    fun `零金额显示`() {
        val tx = transaction(amountCents = 0)
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("0.00", fields[1])
    }

    // ── CSV 转义 ────────────────────────────────────────────

    @Test
    fun `字段不含特殊字符时不加引号`() {
        assertEquals("hello", CsvExporter.csvEscape("hello"))
        assertEquals("abc123", CsvExporter.csvEscape("abc123"))
    }

    @Test
    fun `字段含逗号时加双引号包裹`() {
        val escaped = CsvExporter.csvEscape("招商银行, 储蓄卡")
        assertEquals("\"招商银行, 储蓄卡\"", escaped)
    }

    @Test
    fun `字段含双引号时转义`() {
        val escaped = CsvExporter.csvEscape("商户\"名称\"")
        assertEquals("\"商户\"\"名称\"\"\"", escaped)
    }

    @Test
    fun `字段含换行符时加双引号包裹`() {
        val escaped = CsvExporter.csvEscape("line1\nline2")
        assertEquals("\"line1\nline2\"", escaped)
    }

    @Test
    fun `商户名含逗号时整行导出正确`() {
        val tx = transaction(merchant = "某某公司, 北京分部")
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        // 第二行应包含被引号包裹的商户名
        assertTrue(lines[1].contains("\"某某公司, 北京分部\""))
    }

    // ── 来源字段 ────────────────────────────────────────────

    @Test
    fun `来源字段正确导出`() {
        val tx = transaction(source = "notification:支付宝")
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("notification:支付宝", fields[5])
    }

    @Test
    fun `OCR 来源正确导出`() {
        val tx = transaction(source = "ocr:支付宝")
        val csv = CsvExporter.export(listOf(tx), categoryNames)
        val fields = csv.trim().lines()[1].split(",")
        assertEquals("ocr:支付宝", fields[5])
    }

    // ── 辅助 ────────────────────────────────────────────────

    private fun transaction(
        amountCents: Long = 1000,
        categoryId: Long? = null,
        merchant: String? = null,
        note: String? = null,
        source: String = "manual"
    ): TransactionEntity {
        return TransactionEntity(
            amountCents = amountCents,
            categoryId = categoryId,
            merchant = merchant,
            note = note,
            occurredAtMillis = 1700000000000L,
            source = source
        )
    }
}
