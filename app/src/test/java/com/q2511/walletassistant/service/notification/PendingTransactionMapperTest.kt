package com.q2511.walletassistant.service.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingTransactionMapperTest {
    @Test
    fun shouldCreatePendingTransaction_returnsTrueWhenCategoryIsUnknown() {
        val parsedPayment = ParsedPaymentNotification(
            channel = PaymentChannel.WeChat,
            amountCents = 2850,
            merchant = "未知商户",
            suggestedCategory = null
        )

        assertTrue(shouldCreatePendingTransaction(parsedPayment))
    }

    @Test
    fun shouldCreatePendingTransaction_returnsFalseWhenCategoryIsSuggested() {
        val parsedPayment = ParsedPaymentNotification(
            channel = PaymentChannel.WeChat,
            amountCents = 2850,
            merchant = "沙县小吃",
            suggestedCategory = SuggestedCategory(
                categoryId = 1,
                categoryName = "饮食",
                matchedKeyword = "沙县"
            )
        )

        assertFalse(shouldCreatePendingTransaction(parsedPayment))
    }

    @Test
    fun buildPendingTransaction_copiesParsedPaymentAndRawNotification() {
        val pendingTransaction = buildPendingTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.Alipay,
                amountCents = 990,
                merchant = "未知商户",
                suggestedCategory = null
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.eg.android.AlipayGphone",
                title = "支付宝",
                text = "你已支付 9.90 元",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )

        assertEquals("支付宝", pendingTransaction.channel)
        assertEquals(990L, pendingTransaction.amountCents)
        assertEquals("未知商户", pendingTransaction.merchant)
        assertEquals("支付宝", pendingTransaction.rawTitle)
        assertEquals("你已支付 9.90 元", pendingTransaction.rawText)
        assertEquals(1_800_000_000_000, pendingTransaction.notificationPostTimeMillis)
        assertEquals(1_800_000_000_001, pendingTransaction.createdAtMillis)
        assertEquals(null, pendingTransaction.orderNumber)
    }

    @Test
    fun buildPendingTransaction_extractsOrderNumber() {
        val pendingTransaction = buildPendingTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.Alipay,
                amountCents = 5900,
                merchant = "美团外卖",
                suggestedCategory = null
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.eg.android.AlipayGphone",
                title = "支付宝",
                text = "你已支付 59.00 元，订单号：20240612164200123456",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )

        assertEquals("20240612164200123456", pendingTransaction.orderNumber)
    }

    @Test
    fun buildPendingTransaction_orderNumberNullWhenAbsent() {
        val pendingTransaction = buildPendingTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.CmbBank,
                amountCents = 1905,
                merchant = null,
                suggestedCategory = null
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "cmb.pb",
                title = "招商银行",
                text = "发生快捷支付扣款，人民币19.05",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )

        assertEquals(null, pendingTransaction.orderNumber)
    }
}
