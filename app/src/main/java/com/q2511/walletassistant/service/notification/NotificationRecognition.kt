package com.q2511.walletassistant.service.notification

data class NotificationRecognition(
    val resultType: NotificationRecognitionResultType,
    val reason: String,
    val channel: PaymentChannel?,
    val amountCents: Long?,
    val merchant: String?,
    val suggestedCategory: SuggestedCategory?
)

enum class NotificationRecognitionResultType(
    val displayName: String
) {
    AutoSaved("自动入账"),
    PendingConfirmation("进入待确认"),
    MissingAmount("未识别金额"),
    Ignored("已忽略")
}

fun analyzeNotificationRecognition(
    debugInfo: NotificationDebugInfo,
    userRules: List<com.q2511.walletassistant.data.local.MerchantRuleEntity> = emptyList()
): NotificationRecognition {
    val channel = paymentChannelOf(debugInfo.packageName)
    if (channel == null) {
        val reason = if (debugInfo.packageName in knownOrderAppPackages) {
            "这是订单 App 通知；当前只支持支付和银行卡扣款通知自动入账"
        } else {
            "不是已支持的支付或银行卡扣款通知"
        }
        return NotificationRecognition(
            resultType = NotificationRecognitionResultType.Ignored,
            reason = reason,
            channel = null,
            amountCents = null,
            merchant = null,
            suggestedCategory = null
        )
    }

    val combinedText = combineNotificationText(debugInfo)
    if (!isExpensePaymentText(combinedText)) {
        return NotificationRecognition(
            resultType = NotificationRecognitionResultType.Ignored,
            reason = "这不是支出通知，可能是退款、收入或空通知",
            channel = channel,
            amountCents = parsePaymentAmountCents(combinedText),
            merchant = parseMerchant(combinedText),
            suggestedCategory = null
        )
    }

    val amountCents = parsePaymentAmountCents(combinedText)
    if (amountCents == null) {
        return NotificationRecognition(
            resultType = NotificationRecognitionResultType.MissingAmount,
            reason = "通知内容里没有识别到可用的支出金额",
            channel = channel,
            amountCents = null,
            merchant = parseMerchant(combinedText),
            suggestedCategory = null
        )
    }

    val merchant = parseMerchant(combinedText)
    val suggestedCategory = suggestCategoryForMerchant(merchant, userRules)
    if (suggestedCategory == null) {
        return NotificationRecognition(
            resultType = NotificationRecognitionResultType.PendingConfirmation,
            reason = "已识别金额，但商户没有匹配到分类规则，需要手动确认",
            channel = channel,
            amountCents = amountCents,
            merchant = merchant,
            suggestedCategory = null
        )
    }

    return NotificationRecognition(
        resultType = NotificationRecognitionResultType.AutoSaved,
        reason = "已识别金额、商户和分类，可自动加入账单",
        channel = channel,
        amountCents = amountCents,
        merchant = merchant,
        suggestedCategory = suggestedCategory
    )
}

fun combineNotificationText(debugInfo: NotificationDebugInfo): String {
    return listOfNotNull(debugInfo.title, debugInfo.text)
        .joinToString(" ")
        .trim()
}

private val knownOrderAppPackages = setOf(
    "com.taobao.taobao",
    "com.tmall.wireless",
    "com.jingdong.app.mall",
    "com.xunmeng.pinduoduo",
    "com.sankuai.meituan",
    "me.ele",
    "com.dianping.v1",
    "com.ss.android.ugc.aweme",
    "com.kuaishou.nebula",
    "com.qunar",
    "ctrip.android.view"
)
