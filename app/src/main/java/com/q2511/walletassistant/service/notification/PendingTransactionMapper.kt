package com.q2511.walletassistant.service.notification

import com.q2511.walletassistant.data.local.PendingTransactionEntity

fun shouldCreatePendingTransaction(parsedPayment: ParsedPaymentNotification): Boolean {
    return parsedPayment.suggestedCategory == null
}

fun buildPendingTransaction(
    parsedPayment: ParsedPaymentNotification,
    debugInfo: NotificationDebugInfo,
    createdAtMillis: Long
): PendingTransactionEntity {
    val combinedText = combineNotificationText(debugInfo)
    return PendingTransactionEntity(
        channel = parsedPayment.channel.displayName,
        amountCents = parsedPayment.amountCents,
        merchant = parsedPayment.merchant,
        rawTitle = debugInfo.title,
        rawText = debugInfo.text,
        notificationPostTimeMillis = debugInfo.postTimeMillis,
        createdAtMillis = createdAtMillis,
        orderNumber = parseOrderNumber(combinedText)
    )
}
