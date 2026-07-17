package com.q2511.walletassistant.ui.transactions

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatAmountYuan(amountCents: Long): String {
    val sign = if (amountCents < 0) "-" else ""
    val absoluteCents = kotlin.math.abs(amountCents)
    val yuan = absoluteCents / 100
    val cents = absoluteCents % 100
    return "$sign$yuan.${cents.toString().padStart(2, '0')}"
}

fun formatTransactionTime(occurredAtMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    return formatter.format(Date(occurredAtMillis))
}
