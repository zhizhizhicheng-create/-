package com.q2511.walletassistant.service.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentNotificationParserTest {
    @Test
    fun paymentChannelOf_detectsSupportedPaymentApps() {
        assertEquals(PaymentChannel.WeChat, paymentChannelOf("com.tencent.mm"))
        assertEquals(PaymentChannel.Alipay, paymentChannelOf("com.eg.android.AlipayGphone"))
        assertEquals(PaymentChannel.CmbBank, paymentChannelOf("cmb.pb"))
        assertEquals(PaymentChannel.IcbcBank, paymentChannelOf("com.icbc"))
        assertEquals(PaymentChannel.CcbBank, paymentChannelOf("com.chinamworld.bocmbci"))
        assertEquals(PaymentChannel.AbcBank, paymentChannelOf("com.android.bankabc"))
        assertEquals(PaymentChannel.BocBank, paymentChannelOf("com.chinamworld.boc"))
        assertEquals(PaymentChannel.BoComBank, paymentChannelOf("com.bankcomm.Bankcomm"))
        assertNull(paymentChannelOf("com.example.other"))
    }

    @Test
    fun parsePaymentAmountCents_extractsYuanAmount() {
        assertEquals(2850L, parsePaymentAmountCents("你已支付 28.50 元"))
        assertEquals(250L, parsePaymentAmountCents("已支付¥2.50"))
        assertEquals(250L, parsePaymentAmountCents("微信支付 已支付￥2.50"))
        assertEquals(350L, parsePaymentAmountCents("微信支付 已支付￥3.50"))
        assertEquals(1905L, parsePaymentAmountCents("发生快捷支付扣款，人民币19.05"))
        assertEquals(120000L, parsePaymentAmountCents("消费人民币1,200.00元"))
        assertNull(parsePaymentAmountCents("普通通知，没有金额"))
        assertNull(parsePaymentAmountCents("订单编号 12345"))
    }

    // ── 新增银行金额格式测试 ──────────────────────────────────

    @Test
    fun parsePaymentAmountCents_extractsBankExpenseAmount() {
        assertEquals(3800L, parsePaymentAmountCents("您尾号1234卡消费支出人民币38.00元"))
        assertEquals(5900L, parsePaymentAmountCents("您尾号5678卡快捷支付支出人民币59.00元"))
        assertEquals(20000L, parsePaymentAmountCents("您尾号9012卡转账支出人民币200.00元"))
        assertEquals(10000L, parsePaymentAmountCents("您尾号3456卡缴费支出人民币100.00元"))
    }

    @Test
    fun parsePaymentAmountCents_extractsQuickPayWithoutKuan() {
        assertEquals(1550L, parsePaymentAmountCents("您尾号7890卡快捷支付人民币15.50元"))
        assertEquals(8800L, parsePaymentAmountCents("快捷支付支出人民币88.00元"))
    }

    @Test
    fun parsePaymentAmountCents_extractsConsumptionAndTopup() {
        assertEquals(5600L, parsePaymentAmountCents("消费支出￥56.00"))
        assertEquals(3000L, parsePaymentAmountCents("充值成功，金额30.00元"))
    }

    @Test
    fun isExpensePaymentText_ignoresRefundNotifications() {
        assertEquals(true, isExpensePaymentText("发生快捷支付扣款，人民币19.05"))
        assertEquals(true, isExpensePaymentText("已支付￥3.50"))
        assertEquals(false, isExpensePaymentText("发生快捷支付退款，人民币19.05"))
        assertEquals(false, isExpensePaymentText("你收到一笔19.05元退款"))
    }

    @Test
    fun isExpensePaymentText_ignoresIncomingTransferPatterns() {
        // "向您转账" 是收入而非支出
        assertEquals(false, isExpensePaymentText("张三向您转账 50.00 元"))
        assertEquals(false, isExpensePaymentText("李四向您收款 100.00 元"))
        assertEquals(false, isExpensePaymentText("王五向您付款 200.00 元"))
        assertEquals(false, isExpensePaymentText("您收到一笔转账人民币100.00元"))
        assertEquals(false, isExpensePaymentText("工资已转入您的账户"))
    }

    @Test
    fun isExpensePaymentText_recognizesNewExpenseKeywords() {
        assertEquals(true, isExpensePaymentText("您尾号1234卡消费支出人民币38.00元"))
        assertEquals(true, isExpensePaymentText("快捷支付成功，金额59.00元"))
        assertEquals(true, isExpensePaymentText("转账支出人民币200.00元"))
        assertEquals(true, isExpensePaymentText("缴费成功，金额100.00元"))
        assertEquals(true, isExpensePaymentText("充值成功，金额30.00元"))
        // "收款商户" 在支出通知中是正常用语，不应被误判为收入
        assertEquals(true, isExpensePaymentText("您尾号5678卡快捷支付支出人民币59.00元，收款商户：美团外卖"))
        assertEquals(true, isExpensePaymentText("收款方：瑞幸咖啡 支付 18.00 元"))
    }

    @Test
    fun parseMerchant_extractsCommonMerchantPatterns() {
        assertEquals("沙县小吃", parseMerchant("你已向沙县小吃支付 28.50 元"))
        assertEquals("瑞幸咖啡", parseMerchant("收款方：瑞幸咖啡 金额 18.00 元"))
        assertEquals("便利店", parseMerchant("商户: 便利店，支付 9.90 元"))
        assertEquals(
            "支付宝-上海欣达妮电子商务有限公司",
            parseMerchant("您账户2051于06月12日16:42在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付扣款，人民币19.05")
        )
        assertNull(parseMerchant("你已支付 28.50 元"))
    }

    @Test
    fun parseMerchant_extractsBankSmsMerchantPatterns() {
        assertEquals("便利蜂", parseMerchant("商户名称：便利蜂 支付 9.90 元"))
        assertEquals("美团外卖", parseMerchant("收款商户：美团外卖 金额 28.50 元"))
        assertEquals("京东商城", parseMerchant("交易商户: 京东商城，消费 199.00 元"))
        assertEquals("张三", parseMerchant("对方户名：张三 转账支出 200.00 元"))
        // 银行短信中的通用括号格式
        assertEquals("支付宝-上海欣达妮电子商务有限公司",
            parseMerchant("您账户2051于06月12日16:42在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付扣款，人民币19.05")
        )
        assertEquals("美团",
            parseMerchant("您尾号1234卡于06月12日17:30在【美团】发生快捷支付，人民币38.00元")
        )
    }

    @Test
    fun parsePaymentNotification_parsesWeChatPayment() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "你已向沙县小吃支付 28.50 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.WeChat, parsed?.channel)
        assertEquals(2850L, parsed?.amountCents)
        assertEquals("沙县小吃", parsed?.merchant)
        assertEquals("饮食", parsed?.suggestedCategory?.categoryName)
    }

    @Test
    fun parsePaymentNotification_parsesWeChatPayAmountWithoutYuanSuffix() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "已支付￥3.50",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.WeChat, parsed?.channel)
        assertEquals(350L, parsed?.amountCents)
        assertEquals(null, parsed?.merchant)
        assertEquals(null, parsed?.suggestedCategory)
    }

    @Test
    fun parsePaymentNotification_parsesCmbQuickPayDebit() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "cmb.pb",
                title = "招商银行",
                text = "您账户2051于06月12日16:42在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付扣款，人民币19.05",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.CmbBank, parsed?.channel)
        assertEquals(1905L, parsed?.amountCents)
        assertEquals("支付宝-上海欣达妮电子商务有限公司", parsed?.merchant)
    }

    @Test
    fun parsePaymentNotification_ignoresCmbQuickPayRefund() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "cmb.pb",
                title = "招商银行",
                text = "您账户2051于06月12日16:43在【支付宝-上海欣达妮电子商务有限公司】发生快捷支付退款，人民币19.05",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertNull(parsed)
    }

    @Test
    fun parsePaymentNotification_ignoresUnsupportedApps() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.example.other",
                title = "普通通知",
                text = "你已支付 28.50 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertNull(parsed)
    }

    // ── 新增银行完整解析测试 ──────────────────────────────────

    @Test
    fun parsePaymentNotification_parsesIcbcBankNotification() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.icbc",
                title = "工商银行",
                text = "您尾号1234卡消费支出人民币38.00元，商户名称：便利蜂",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.IcbcBank, parsed?.channel)
        assertEquals(3800L, parsed?.amountCents)
        assertEquals("便利蜂", parsed?.merchant)
        assertEquals("零食", parsed?.suggestedCategory?.categoryName)
    }

    @Test
    fun parsePaymentNotification_parsesCcbQuickPayNotification() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.chinamworld.bocmbci",
                title = "建设银行",
                text = "您尾号5678卡快捷支付支出人民币59.00元，收款商户：美团外卖",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.CcbBank, parsed?.channel)
        assertEquals(5900L, parsed?.amountCents)
        assertEquals("美团外卖", parsed?.merchant)
        assertEquals("饮食", parsed?.suggestedCategory?.categoryName)
    }

    @Test
    fun parsePaymentNotification_parsesAbcTransferOutNotification() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.android.bankabc",
                title = "农业银行",
                text = "您尾号9012卡转账支出人民币200.00元，对方户名：张三",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.AbcBank, parsed?.channel)
        assertEquals(20000L, parsed?.amountCents)
        assertEquals("张三", parsed?.merchant)
    }

    @Test
    fun parsePaymentNotification_parsesBocBillPayment() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.chinamworld.boc",
                title = "中国银行",
                text = "您尾号3456卡缴费支出人民币100.00元，交易商户：国家电网",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.BocBank, parsed?.channel)
        assertEquals(10000L, parsed?.amountCents)
        assertEquals("国家电网", parsed?.merchant)
    }

    @Test
    fun parsePaymentNotification_parsesBoComQuickPayDebit() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.bankcomm.Bankcomm",
                title = "交通银行",
                text = "您尾号7890卡快捷支付扣款人民币15.50元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertEquals(PaymentChannel.BoComBank, parsed?.channel)
        assertEquals(1550L, parsed?.amountCents)
    }

    @Test
    fun parsePaymentNotification_ignoresIncomingTransfer() {
        // "向您转账" 应该被识别为收入通知，不解析为支出
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.tencent.mm",
                title = "微信支付",
                text = "张三向您转账 50.00 元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertNull(parsed)
    }

    @Test
    fun parsePaymentNotification_ignoresYouReceivedNotification() {
        val parsed = parsePaymentNotification(
            NotificationDebugInfo(
                packageName = "com.icbc",
                title = "工商银行",
                text = "您收到一笔转账人民币100.00元",
                postTimeMillis = 1_800_000_000_000
            )
        )

        assertNull(parsed)
    }

    // ── 指纹和订单号测试 ──────────────────────────────────────

    @Test
    fun computeNotificationFingerprint_returnsConsistentHash() {
        val fp1 = computeNotificationFingerprint(
            "com.tencent.mm", "微信支付", "你已向沙县小吃支付 28.50 元", 2850
        )
        val fp2 = computeNotificationFingerprint(
            "com.tencent.mm", "微信支付", "你已向沙县小吃支付 28.50 元", 2850
        )
        assertEquals(32, fp1.length)
        assertEquals(fp1, fp2)
    }

    @Test
    fun computeNotificationFingerprint_differsByAmount() {
        val fp1 = computeNotificationFingerprint(
            "com.tencent.mm", "微信支付", "你已向沙县小吃支付 28.50 元", 2850
        )
        val fp2 = computeNotificationFingerprint(
            "com.tencent.mm", "微信支付", "你已向沙县小吃支付 28.50 元", 2851
        )
        assert(fp1 != fp2)
    }

    @Test
    fun parseOrderNumber_extractsOrderIds() {
        assertEquals("20240612164200123456", parseOrderNumber("支付成功，订单号：20240612164200123456"))
        assertEquals("TX20240612164200", parseOrderNumber("交易单号 TX20240612164200 已完成"))
        assertEquals("ORD123456789", parseOrderNumber("商户订单号:ORD123456789"))
        assertEquals("SN20240612164200", parseOrderNumber("流水号SN20240612164200"))
    }

    @Test
    fun parseOrderNumber_rejectsShortNumbers() {
        assertNull(parseOrderNumber("订单号 12345"))
        assertNull(parseOrderNumber("普通通知无订单号"))
    }
}
