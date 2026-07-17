package com.q2511.walletassistant.service.notification

import android.app.Notification
import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationDebugInfoTest {
    @Test
    fun buildNotificationDebugInfo_extractsTitleAndText() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "微信支付")
            putCharSequence(Notification.EXTRA_TEXT, "你已支付 28.50 元")
        }

        val debugInfo = buildNotificationDebugInfo(
            packageName = "com.tencent.mm",
            extras = extras,
            postTimeMillis = 1_800_000_000_000
        )

        assertEquals("com.tencent.mm", debugInfo.packageName)
        assertEquals("微信支付", debugInfo.title)
        assertEquals("你已支付 28.50 元", debugInfo.text)
        assertEquals(1_800_000_000_000, debugInfo.postTimeMillis)
    }

    @Test
    fun buildNotificationDebugInfo_handlesMissingExtras() {
        val debugInfo = buildNotificationDebugInfo(
            packageName = "com.alipay.mobile",
            extras = null,
            postTimeMillis = 1_800_000_000_001
        )

        assertEquals("com.alipay.mobile", debugInfo.packageName)
        assertNull(debugInfo.title)
        assertNull(debugInfo.text)
    }

    @Test
    fun toLogMessage_includesBasicFields() {
        val logMessage = NotificationDebugInfo(
            packageName = "com.tencent.mm",
            title = "微信支付",
            text = "你已支付 28.50 元",
            postTimeMillis = 1_800_000_000_000
        ).toLogMessage()

        assertEquals(
            "package=com.tencent.mm, title=微信支付, text=你已支付 28.50 元, postTime=1800000000000",
            logMessage
        )
    }

    @Test
    fun buildNotificationDebugInfo_fallsBackToBigText() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "招商银行")
            putCharSequence(Notification.EXTRA_BIG_TEXT, "您账户2051发生快捷支付扣款，人民币18.99")
        }

        val debugInfo = buildNotificationDebugInfo(
            packageName = "cmb.pb",
            extras = extras,
            postTimeMillis = 1_800_000_000_000
        )

        assertEquals("招商银行", debugInfo.title)
        assertEquals("您账户2051发生快捷支付扣款，人民币18.99", debugInfo.text)
    }

    @Test
    fun buildNotificationDebugInfo_fallsBackToTickerText() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "招商银行")
        }

        val debugInfo = buildNotificationDebugInfo(
            packageName = "cmb.pb",
            extras = extras,
            postTimeMillis = 1_800_000_000_000,
            tickerText = "快捷支付扣款人民币18.99元"
        )

        assertEquals("招商银行", debugInfo.title)
        assertEquals("快捷支付扣款人民币18.99元", debugInfo.text)
    }

    @Test
    fun buildNotificationDebugInfo_prefersStandardTextOverFallbacks() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "招商银行")
            putCharSequence(Notification.EXTRA_TEXT, "标准文本")
            putCharSequence(Notification.EXTRA_BIG_TEXT, "BigText 文本")
        }

        val debugInfo = buildNotificationDebugInfo(
            packageName = "cmb.pb",
            extras = extras,
            postTimeMillis = 1_800_000_000_000,
            tickerText = "ticker 文本"
        )

        // 优先使用 EXTRA_TEXT，即使有其他兜底来源
        assertEquals("标准文本", debugInfo.text)
    }
}
