package com.q2511.walletassistant.service.export

import com.q2511.walletassistant.data.local.BackupData
import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupExporterTest {

    @Test
    fun `空备份往返一致`() {
        val original = BackupData()
        val json = BackupExporter.export(original, createdAt = 123L, appVersion = "1.0")
        val restored = BackupExporter.parse(json)
        assertEquals(0, restored.transactions.size)
        assertEquals(0, restored.categories.size)
        assertEquals(0, restored.budgets.size)
        assertEquals(0, restored.pendingTransactions.size)
    }

    @Test
    fun `导出的 JSON 包含版本号和时间戳`() {
        val json = BackupExporter.export(BackupData(), createdAt = 999L, appVersion = "1.0")
        val root = JSONObject(json)
        assertEquals(1, root.getInt("version"))
        assertEquals(999L, root.getLong("createdAt"))
        assertEquals("1.0", root.getString("appVersion"))
    }

    @Test
    fun `交易带全部字段往返一致`() {
        val tx = TransactionEntity(
            id = 5,
            amountCents = 2850,
            categoryId = 1L,
            merchant = "瑞幸咖啡",
            note = "早餐",
            occurredAtMillis = 1718500000000L,
            source = "manual",
            includeInBudget = false,
            createdAtMillis = 1718500000001L,
            updatedAtMillis = 1718500000002L
        )
        val data = BackupData(transactions = listOf(tx))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(1, restored.transactions.size)
        assertEquals(tx, restored.transactions[0])
    }

    @Test
    fun `交易可空字段为 null 时省略 key 且往返一致`() {
        val tx = TransactionEntity(
            id = 1,
            amountCents = 1000,
            categoryId = null,
            merchant = null,
            note = null,
            occurredAtMillis = 1700000000000L,
            source = "notification:wechat"
        )
        val data = BackupData(transactions = listOf(tx))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(1, restored.transactions.size)
        assertEquals(tx, restored.transactions[0])
        assertNull(restored.transactions[0].categoryId)
        assertNull(restored.transactions[0].merchant)
    }

    @Test
    fun `分类带全部字段往返一致`() {
        val category = CategoryEntity(
            id = 10,
            name = "其他",
            parentId = 3L,
            iconText = "他",
            colorHex = "#9A9AA0",
            sortOrder = 99,
            isDefault = false,
            isActive = false
        )
        val data = BackupData(categories = listOf(category))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(category, restored.categories[0])
    }

    @Test
    fun `预算复合主键往返一致`() {
        val budget = BudgetEntity(
            month = "2026-06",
            categoryId = 1L,
            amountCents = 300000,
            alertRatio = 0.9f,
            rolloverEnabled = true,
            updatedAtMillis = 1718500000000L
        )
        val data = BackupData(budgets = listOf(budget))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(budget, restored.budgets[0])
    }

    @Test
    fun `待确认交易带全部字段往返一致`() {
        val pending = PendingTransactionEntity(
            id = 7,
            channel = "wechat",
            amountCents = 1590,
            merchant = "便利店",
            rawTitle = "微信支付",
            rawText = "微信支付 15.90",
            notificationPostTimeMillis = 1718500000000L,
            createdAtMillis = 1718500000001L,
            isResolved = true
        )
        val data = BackupData(pendingTransactions = listOf(pending))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(pending, restored.pendingTransactions[0])
    }

    @Test
    fun `待确认交易可空字段为 null 时往返一致`() {
        val pending = PendingTransactionEntity(
            id = 1,
            channel = "alipay",
            amountCents = 500,
            merchant = null,
            rawTitle = null,
            rawText = null,
            notificationPostTimeMillis = 1700000000000L,
            createdAtMillis = 1700000000001L
        )
        val data = BackupData(pendingTransactions = listOf(pending))
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(pending, restored.pendingTransactions[0])
    }

    @Test
    fun `多表混合数据往返一致`() {
        val data = BackupData(
            transactions = listOf(
                TransactionEntity(id = 1, amountCents = 100, occurredAtMillis = 1L, source = "manual")
            ),
            categories = listOf(
                CategoryEntity(id = 1, name = "饮食", iconText = "饭", colorHex = "#FF9F0A", sortOrder = 0)
            ),
            budgets = listOf(
                BudgetEntity(month = "2026-06", categoryId = 1L, amountCents = 2000, updatedAtMillis = 1L)
            ),
            pendingTransactions = listOf(
                PendingTransactionEntity(
                    id = 1, channel = "wechat", amountCents = 50,
                    merchant = null, rawTitle = null, rawText = null,
                    notificationPostTimeMillis = 1L, createdAtMillis = 1L
                )
            )
        )
        val restored = BackupExporter.parse(BackupExporter.export(data))
        assertEquals(data, restored)
    }

    // ── 异常分支：损坏文件不能破坏现有数据 ───────────────────

    @Test
    fun `损坏的 JSON 抛 BackupFormatException`() {
        try {
            BackupExporter.parse("这不是 json {{{")
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("合法的 JSON"))
        }
    }

    @Test
    fun `顶层是数组时抛 BackupFormatException`() {
        try {
            BackupExporter.parse("[1, 2, 3]")
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            // JSONObject 构造失败被包装
        }
    }

    @Test
    fun `缺少 version 字段抛 BackupFormatException`() {
        val json = """{"transactions": [], "categories": [], "budgets": [], "pendingTransactions": []}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("版本"))
        }
    }

    @Test
    fun `不支持的 version 抛 BackupFormatException`() {
        val json = """{"version": 99}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("版本"))
        }
    }

    @Test
    fun `缺少某张表的 key 抛 BackupFormatException`() {
        val json = """{"version": 1, "transactions": [], "categories": [], "budgets": []}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("pendingTransactions"))
        }
    }

    @Test
    fun `表的 key 不是数组时抛 BackupFormatException`() {
        val json = """{"version": 1, "transactions": "oops", "categories": [], "budgets": [], "pendingTransactions": []}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("transactions"))
        }
    }

    @Test
    fun `交易记录缺少必需字段抛 BackupFormatException`() {
        val json = """{"version": 1, "transactions": [{"id": 1}], "categories": [], "budgets": [], "pendingTransactions": []}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("transactions"))
        }
    }

    @Test
    fun `数组元素不是对象时抛 BackupFormatException`() {
        val json = """{"version": 1, "transactions": [123], "categories": [], "budgets": [], "pendingTransactions": []}"""
        try {
            BackupExporter.parse(json)
            fail("应抛 BackupFormatException")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.contains("transactions"))
        }
    }

    @Test
    fun `includeInBudget 缺失时回退默认 true`() {
        val json = """{"version": 1, "transactions": [{"id": 1, "amountCents": 100, "occurredAtMillis": 1, "source": "manual", "createdAtMillis": 1, "updatedAtMillis": 1}], "categories": [], "budgets": [], "pendingTransactions": []}"""
        val restored = BackupExporter.parse(json)
        assertEquals(true, restored.transactions[0].includeInBudget)
    }

    @Test
    fun `大金额 Long 字段不丢失精度`() {
        val tx = TransactionEntity(
            id = 1,
            amountCents = 9999999999L, // 约 9 位数分，远超 int 范围
            occurredAtMillis = 1L,
            source = "manual"
        )
        val restored = BackupExporter.parse(BackupExporter.export(BackupData(transactions = listOf(tx))))
        assertEquals(9999999999L, restored.transactions[0].amountCents)
    }
}
