package com.q2511.walletassistant.service.ocr

import com.q2511.walletassistant.service.notification.PaymentChannel
import com.q2511.walletassistant.service.notification.SuggestedCategory
import com.q2511.walletassistant.service.notification.parseMerchant
import com.q2511.walletassistant.service.notification.parsePaymentAmountCents
import com.q2511.walletassistant.service.notification.suggestCategoryForMerchant

/**
 * OCR 识别结果经过账单解析后的结构化数据。
 */
data class OcrBillResult(
    /** 金额，单位：分 */
    val amountCents: Long,
    /** 商户名称，可能为 null */
    val merchant: String?,
    /** 支付渠道（"支付宝"、"微信"、"招商银行"），可能为 null */
    val channel: String?,
    /** 根据商户名匹配到的建议分类，可能为 null */
    val suggestedCategory: SuggestedCategory?,
    /** OCR 识别的原始文本，用于后续创建交易记录 */
    val rawText: String
)

/**
 * 从 OCR 识别的原始文本中提取账单信息。
 *
 * 复用通知解析模块中的金额提取、商户提取、分类建议逻辑，
 * 保证 OCR 路径与通知监听路径的行为一致。
 *
 * 当通知解析的金额正则匹配失败时，会尝试更宽松的 OCR 兜底模式，
 * 以应对 OCR 文本中多样化的表述（如"消费支出 ¥156.00"等）。
 *
 * @param text OCR 识别出的原始文本
 * @return 解析后的账单信息，如果无法识别金额则返回 null
 */
fun parseOcrBill(text: String): OcrBillResult? {
    val trimmed = text.trim()
    if (trimmed.isBlank()) return null

    // OCR 专用支出检测：比通知解析更宽松，因为 OCR 截图中会出现
    // "转账"、"快捷支付"等通知文本中不常见的关键词
    if (!isOcrExpenseText(trimmed)) return null

    // 金额提取：先用通知解析的正则（精确锚定），再用 OCR 兜底模式
    val amountCents = parsePaymentAmountCents(trimmed)
        ?: parseOcrFallbackAmountCents(trimmed)
        ?: return null

    // 商户提取：复用通知解析逻辑 + OCR 专属兜底
    val merchant = parseMerchant(trimmed)
        ?: parseOcrFallbackMerchant(trimmed)

    // 渠道检测：智能识别支付渠道
    val channel = detectChannel(trimmed)

    // 分类建议（复用通知解析逻辑）
    val suggestedCategory = suggestCategoryForMerchant(merchant)

    return OcrBillResult(
        amountCents = amountCents,
        merchant = merchant,
        channel = channel,
        suggestedCategory = suggestedCategory,
        rawText = trimmed
    )
}

// ── OCR 专用支出检测 ──────────────────────────────────────────

/**
 * OCR 文本的支出检测，比通知解析的 [isExpensePaymentText] 更宽松。
 *
 * OCR 截图中常见的"转账"、"快捷支付"等关键词不在通知解析的 expenseKeywords 中，
 * 但在账单截图上下文中确实表示支出。同时保留收入/退款关键词的排除逻辑。
 */
private fun isOcrExpenseText(text: String): Boolean {
    // 排除明确的收入/退款场景（复用通知解析的关键词列表）
    if (incomeKeywords.any { text.contains(it, ignoreCase = true) }) return false

    // OCR 路径中更宽松的支出关键词
    return ocrExpenseKeywords.any { text.contains(it, ignoreCase = true) }
}

private val ocrExpenseKeywords = listOf(
    "已支付", "支付", "付款", "消费", "支出", "扣款",
    "快捷支付", "转账"
)

/** 收入/退款关键词，与通知解析模块保持一致 */
private val incomeKeywords = listOf(
    "退款", "退回", "退还", "收入", "收款", "到账"
)

// ── OCR 兜底金额提取 ──────────────────────────────────────────

/**
 * OCR 专用金额兜底提取。
 *
 * 通知解析的正则对"消费支出"这类 OCR 常见连写支持不足，
 * 这里用更宽松的策略：找到任何"支出/消费/扣款"附近的数字+元组合。
 */
private fun parseOcrFallbackAmountCents(text: String): Long? {
    ocrAmountRegexes.forEach { regex ->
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

private val ocrAmountRegexes = listOf(
    // "消费支出 ¥156.00"、"快捷支付支出人民币59.00元"
    Regex("""(?:快捷支付)?(?:消费)?支出\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:元)?"""),
    // "消费 ¥9.90"、"消费￥9.90"
    Regex("""消费\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)"""),
    // "扣款 ¥X.XX" (银行卡扣款)
    Regex("""扣款\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)"""),
    // "转账 ¥X.XX" (转账)
    Regex("""转账\s*(?:人民币|￥|¥)?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)"""),
)

// ── OCR 兜底商户提取 ──────────────────────────────────────────

/**
 * OCR 专属商户名兜底提取。
 *
 * 通知解析的 [parseMerchant] 覆盖了"向X支付"、"收款方：X"、"商户：X"等模式。
 * 银行短信 OCR 中常见的"商户名称：X"不在通知解析的覆盖范围内，这里补充处理。
 */
private fun parseOcrFallbackMerchant(text: String): String? {
    ocrMerchantRegexes.forEach { regex ->
        val merchant = regex.find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.trim('，', ',', '。', ' ')
        if (!merchant.isNullOrBlank()) return merchant
    }
    return null
}

private val ocrMerchantRegexes = listOf(
    // "商户名称：便利蜂"、"商户名称:便利蜂"
    Regex("""商户名称[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
    // "收款商户：XXX" (部分银行短信)
    Regex("""收款商户[:：]\s*(.+?)(?:\s|，|,|。|$)"""),
)

// ── 渠道检测 ──────────────────────────────────────────────────

/**
 * 从 OCR 文本中智能检测支付渠道。
 *
 * 策略：
 * 1. 先检查支付 App 渠道（支付宝、微信），这些是支付发起方
 * 2. 再检查银行关键词，作为兜底
 *
 * 优先级：支付宝/微信 > 银行名称
 */
private fun detectChannel(text: String): String? {
    // 先检测支付 App（高优先级：支付宝、微信屏幕截图）
    PaymentChannel.entries.forEach { channel ->
        if (text.contains(channel.displayName)) {
            return channel.displayName
        }
    }

    // 兜底：银行短信 OCR
    val bankKeywords = listOf(
        "招商银行" to listOf("招商银行", "招行"),
        "工商银行" to listOf("工商银行", "工行"),
        "建设银行" to listOf("建设银行", "建行"),
        "农业银行" to listOf("农业银行", "农行"),
        "中国银行" to listOf("中国银行", "中行"),
        "交通银行" to listOf("交通银行", "交行"),
        "邮储银行" to listOf("邮储银行", "邮政储蓄"),
        "浦发银行" to listOf("浦发银行", "浦发"),
        "中信银行" to listOf("中信银行", "中信"),
        "光大银行" to listOf("光大银行", "光大"),
        "民生银行" to listOf("民生银行", "民生"),
        "平安银行" to listOf("平安银行", "平安"),
        "兴业银行" to listOf("兴业银行", "兴业"),
        "广发银行" to listOf("广发银行", "广发")
    )

    bankKeywords.forEach { (displayName, keywords) ->
        if (keywords.any { text.contains(it) }) {
            return displayName
        }
    }

    return null
}
