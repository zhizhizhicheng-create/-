package com.q2511.walletassistant.service.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoTransactionMapperTest {
    @Test
    fun shouldAutoSaveTransaction_returnsTrueWhenCategoryIsSuggested() {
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

        assertTrue(shouldAutoSaveTransaction(parsedPayment))
    }

    @Test
    fun shouldAutoSaveTransaction_returnsFalseWhenCategoryIsMissing() {
        val parsedPayment = ParsedPaymentNotification(
            channel = PaymentChannel.WeChat,
            amountCents = 2850,
            merchant = "未知商户",
            suggestedCategory = null
        )

        assertFalse(shouldAutoSaveTransaction(parsedPayment))
    }

    @Test
    fun buildAutoSavedTransaction_mapsParsedPaymentToTransaction() {
        val transaction = buildAutoSavedTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.WeChat,
                amountCents = 2850,
                merchant = "沙县小吃",
                suggestedCategory = SuggestedCategory(
                    categoryId = 1,
                    categoryName = "饮食",
                    matchedKeyword = "沙县"
                )
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你已向沙县小吃支付 28.50 元",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )

        assertEquals(2850L, transaction.amountCents)
        assertEquals(1L, transaction.categoryId)
        assertEquals("沙县小吃", transaction.merchant)
        assertEquals("通知自动识别", transaction.note)
        assertEquals(1_800_000_000_000, transaction.occurredAtMillis)
        assertEquals("notification:微信", transaction.source)
        assertEquals("通知自动识别", transaction.note)
    }

    @Test
    fun buildAutoSavedTransaction_includesNotificationFingerprint() {
        val transaction = buildAutoSavedTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.Alipay,
                amountCents = 12800,
                merchant = "淘宝",
                suggestedCategory = SuggestedCategory(
                    categoryId = 5,
                    categoryName = "购物",
                    matchedKeyword = "淘宝"
                )
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.eg.android.AlipayGphone",
                title = "支付宝",
                text = "你已向淘宝支付 128.00 元",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )

        // 指纹不为空且长度正确（MD5 hex = 32 字符）
        val fingerprint = transaction.notificationFingerprint
        assertEquals(32, fingerprint?.length)
    }

    @Test
    fun buildAutoSavedTransaction_fingerprintDiffersForDifferentAmounts() {
        val t1 = buildAutoSavedTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.WeChat,
                amountCents = 1000,
                merchant = "沙县小吃",
                suggestedCategory = SuggestedCategory(1, "饮食", "沙县")
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你已向沙县小吃支付 10.00 元",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_001
        )
        val t2 = buildAutoSavedTransaction(
            parsedPayment = ParsedPaymentNotification(
                channel = PaymentChannel.WeChat,
                amountCents = 2000,
                merchant = "沙县小吃",
                suggestedCategory = SuggestedCategory(1, "饮食", "沙县")
            ),
            debugInfo = NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你已向沙县小吃支付 20.00 元",
                postTimeMillis = 1_800_000_000_000
            ),
            createdAtMillis = 1_800_000_000_002
        )

        // 不同金额应产生不同指纹
        val fp1 = t1.notificationFingerprint
        val fp2 = t2.notificationFingerprint
        assertEquals(32, fp1?.length)
        assertEquals(32, fp2?.length)
        assert(fp1 != fp2)
    }
}
