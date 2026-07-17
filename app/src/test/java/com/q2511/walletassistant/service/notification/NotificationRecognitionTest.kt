package com.q2511.walletassistant.service.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationRecognitionTest {
    @Test
    fun analyzeNotificationRecognition_marksTaobaoNotificationAsIgnored() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.taobao.taobao",
                title = "淘宝",
                text = "订单已支付",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
        assertEquals(null, recognition.channel)
    }

    @Test
    fun analyzeNotificationRecognition_marksPaymentWithoutAmountAsMissingAmount() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你有一条支付消息",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.MissingAmount, recognition.resultType)
        assertEquals(PaymentChannel.WeChat, recognition.channel)
    }

    @Test
    fun analyzeNotificationRecognition_marksUnknownMerchantAsPending() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你已向未知商户支付 28.50 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.PendingConfirmation, recognition.resultType)
        assertEquals(2850L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_marksWechatPayWithoutMerchantAsPending() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "已支付￥3.50",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.PendingConfirmation, recognition.resultType)
        assertEquals(350L, recognition.amountCents)
        assertEquals(null, recognition.merchant)
    }

    @Test
    fun analyzeNotificationRecognition_marksCmbDebitAsPendingWhenCategoryIsMissing() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "cmb.pb",
                title = "招商银行",
                text = "您账户2051于06月12日16:42在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付扣款，人民币19.05",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.PendingConfirmation, recognition.resultType)
        assertEquals(PaymentChannel.CmbBank, recognition.channel)
        assertEquals(1905L, recognition.amountCents)
        assertEquals("支付宝-上海欣达妮电子商务有限公司", recognition.merchant)
    }

    @Test
    fun analyzeNotificationRecognition_ignoresCmbRefund() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "cmb.pb",
                title = "招商银行",
                text = "您账户2051于06月12日16:43在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付退款，人民币19.05",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
        assertEquals(PaymentChannel.CmbBank, recognition.channel)
        assertEquals(1905L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_marksKnownMerchantAsAutoSaved() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.eg.android.AlipayGphone",
                title = "支付宝",
                text = "你已向淘宝支付 128.00 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.AutoSaved, recognition.resultType)
        assertEquals("购物", recognition.suggestedCategory?.categoryName)
    }

    // ── 新增银行渠道测试 ──────────────────────────────────────

    @Test
    fun analyzeNotificationRecognition_recognizesIcbcPayment() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.icbc",
                title = "工商银行",
                text = "您尾号1234卡消费支出人民币38.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.PendingConfirmation, recognition.resultType)
        assertEquals(PaymentChannel.IcbcBank, recognition.channel)
        assertEquals(3800L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_recognizesCcbPayment() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.chinamworld.bocmbci",
                title = "建设银行",
                text = "您尾号5678卡快捷支付支出人民币59.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.PendingConfirmation, recognition.resultType)
        assertEquals(PaymentChannel.CcbBank, recognition.channel)
        assertEquals(5900L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_recognizesAbcPayment() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.android.bankabc",
                title = "农业银行",
                text = "您尾号9012卡转账支出人民币200.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.AbcBank, recognition.channel)
        assertEquals(20000L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_recognizesBocPayment() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.chinamworld.boc",
                title = "中国银行",
                text = "您尾号3456卡缴费支出人民币100.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.BocBank, recognition.channel)
        assertEquals(10000L, recognition.amountCents)
    }

    @Test
    fun analyzeNotificationRecognition_recognizesBoComPayment() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.bankcomm.Bankcomm",
                title = "交通银行",
                text = "您尾号7890卡快捷支付扣款人民币15.50元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.BoComBank, recognition.channel)
        assertEquals(1550L, recognition.amountCents)
    }

    // ── 收入上下文判断测试 ────────────────────────────────────

    @Test
    fun analyzeNotificationRecognition_ignoresIncomingTransfer() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "张三向您转账 50.00 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
    }

    @Test
    fun analyzeNotificationRecognition_ignoresYouReceived() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.icbc",
                title = "工商银行",
                text = "您收到一笔转账人民币100.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
    }

    // ── 新增订单 App 包名测试 ──────────────────────────────────

    @Test
    fun analyzeNotificationRecognition_marksMeituanAsIgnored() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.sankuai.meituan",
                title = "美团",
                text = "订单支付成功",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
        assertEquals(null, recognition.channel)
    }

    @Test
    fun analyzeNotificationRecognition_marksJdAsIgnored() {
        val recognition = analyzeNotificationRecognition(
            NotificationDebugInfo(
                packageName = "com.jingdong.app.mall",
                title = "京东",
                text = "您的订单已支付",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(NotificationRecognitionResultType.Ignored, recognition.resultType)
        assertEquals(null, recognition.channel)
    }
}
