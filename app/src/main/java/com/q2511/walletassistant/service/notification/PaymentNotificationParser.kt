package com.q2511.walletassistant.service.notification

data class ParsedPaymentNotification(
    val channel: PaymentChannel,
    val amountCents: Long,
    val merchant: String?,
    val suggestedCategory: SuggestedCategory? = null
) {
    fun toLogMessage(): String {
        return "channel=${channel.displayName}, amountCents=$amountCents, merchant=${merchant.orEmpty()}, suggestedCategory=${suggestedCategory?.categoryName.orEmpty()}"
    }
}

enum class PaymentChannel(
    val packageName: String,
    val displayName: String
) {
    WeChat("com.tencent.mm", "微信"),
    Alipay("com.eg.android.AlipayGphone", "支付宝"),
    CmbBank("cmb.pb", "招商银行"),
    IcbcBank("com.icbc", "工商银行"),
    CcbBank("com.chinamworld.bocmbci", "建设银行"),
    AbcBank("com.android.bankabc", "农业银行"),
    BocBank("com.chinamworld.boc", "中国银行"),
    BoComBank("com.bankcomm.Bankcomm", "交通银行")
}

/**
 * 计算通知文本指纹（MD5 hex）。
 *
 * 输入：packageName + title + text + amountCents
 * 用于去重：相同指纹的通知被认为是同一条支付通知的重复推送。
 */
fun computeNotificationFingerprint(
    packageName: String,
    title: String?,
    text: String?,
    amountCents: Long
): String {
    val input = "${packageName}|${title.orEmpty()}|${text.orEmpty()}|$amountCents"
    val digest = java.security.MessageDigest.getInstance("MD5")
    val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
    return hashBytes.joinToString("") { "%02x".format(it) }
}

/**
 * 从通知文本中提取订单号/交易单号/流水号。
 *
 * 匹配模式：订单号/交易单号/流水号/商户订单号 后跟字母数字串。
 * 用于更精准的去重判断。
 */
fun parseOrderNumber(text: String): String? {
    val regex = Regex("""(?:订单号|交易单号|流水号|商户订单号)[:：]?\s*([A-Za-z0-9_-]+)""")
    return regex.find(text)?.groupValues?.getOrNull(1)?.takeIf { it.length >= 6 }
}

fun parsePaymentNotification(
    debugInfo: NotificationDebugInfo,
    userRules: List<com.q2511.walletassistant.data.local.MerchantRuleEntity> = emptyList()
): ParsedPaymentNotification? {
    val channel = paymentChannelOf(debugInfo.packageName) ?: return null
    val combinedText = combineNotificationText(debugInfo)
    if (!isExpensePaymentText(combinedText)) return null
    val amountCents = parsePaymentAmountCents(combinedText) ?: return null
    val merchant = parseMerchant(combinedText)

    return ParsedPaymentNotification(
        channel = channel,
        amountCents = amountCents,
        merchant = merchant,
        suggestedCategory = suggestCategoryForMerchant(merchant, userRules)
    )
}

fun paymentChannelOf(packageName: String): PaymentChannel? {
    return PaymentChannel.entries.firstOrNull { it.packageName == packageName }
}

fun isExpensePaymentText(text: String): Boolean {
    // 明确是收入/转入的通知 → 不是支出
    if (incomeContextPatterns.any { it.containsMatchIn(text) }) return false
    // 包含明确的收入/退款关键词 → 不是支出
    if (incomeKeywords.any { keyword -> text.contains(keyword, ignoreCase = true) }) return false
    // 包含支出关键词 → 是支出
    return expenseKeywords.any { keyword -> text.contains(keyword, ignoreCase = true) }
}

fun parsePaymentAmountCents(text: String): Long? {
    amountRegexes.forEach { regex ->
        val normalized = regex.find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.replace(",", "")
            ?: return@forEach
        return normalized.toBigDecimalOrNull()
            ?.movePointRight(2)
            ?.setScale(0)
            ?.longValueExact()
    }
    return null
}

fun parseMerchant(text: String): String? {
    merchantRegexes.forEach { regex ->
        val merchant = regex.find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.trim('，', ',', '。', ' ')
        if (!merchant.isNullOrBlank()) return merchant
    }
    return null
}

private val amountRegexes = listOf(
    Regex("""(?:已?支付|付款|消费|支出|扣款|转账)\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    Regex("""(?:人民币|￥|¥)\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    Regex("""([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*元"""),
    // 银行短信常见格式：消费支出/快捷支付支出/转账支出/缴费
    Regex("""消费支出\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    Regex("""快捷支付\s*(?:支出|扣款)?\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    Regex("""转账支出\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    Regex("""缴费\s*(?:支出)?\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?""")
)

private val merchantRegexes = listOf(
    Regex("""向(.+?)支付"""),
    Regex("""向(.+?)付款"""),
    Regex("""[在再]【(.+?)】发生快捷支付扣款"""),
    Regex("""[在再]【(.+?)】发生"""),
    Regex("""收款方[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    Regex("""商户[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    // 银行短信常见格式
    Regex("""商户名称[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    Regex("""收款商户[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    Regex("""交易商户[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    Regex("""对方户名[:：]\s*(.+?)(?:\s|，|,|。|$)""")
)

private val expenseKeywords = listOf(
    "已支付",
    "支付",
    "付款",
    "消费",
    "支出",
    "扣款",
    "快捷支付扣款",
    "快捷支付",
    "消费支出",
    "转账支出",
    "缴费",
    "充值"
)

private val incomeKeywords = listOf(
    "退款",
    "退回",
    "退还",
    "收入",
    "到账",
    "已收款",
    "收款成功",
    "收到款项"
)

/** 明确表示钱是「收入/转入」而非支出的上下文模式 */
private val incomeContextPatterns = listOf(
    Regex("""向您\s*(收款|转账|付款)"""),
    Regex("""您收到"""),
    Regex("""转入.*?(?:账户|卡)"""),
    Regex("""(?:收到|已收|到账).*?(?:转账|汇款|款项)""")
)
