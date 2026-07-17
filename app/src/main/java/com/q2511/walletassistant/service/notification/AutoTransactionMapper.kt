package com.q2511.walletassistant.service.notification

import com.q2511.walletassistant.data.local.TransactionEntity

private const val NOTIFICATION_SOURCE_PREFIX = "notification:"
const val NOTIFICATION_DUPLICATE_WINDOW_MILLIS = 2 * 60 * 1000L

fun shouldAutoSaveTransaction(parsedPayment: ParsedPaymentNotification): Boolean {
    return parsedPayment.suggestedCategory != null
}

fun buildAutoSavedTransaction(
    parsedPayment: ParsedPaymentNotification,
    debugInfo: NotificationDebugInfo,
    createdAtMillis: Long
): TransactionEntity {
    val categoryId = requireNotNull(parsedPayment.suggestedCategory).categoryId
    val fingerprint = computeNotificationFingerprint(
        packageName = debugInfo.packageName,
        title = debugInfo.title,
        text = debugInfo.text,
        amountCents = parsedPayment.amountCents
    )
    return TransactionEntity(
        amountCents = parsedPayment.amountCents,
        categoryId = categoryId,
        merchant = parsedPayment.merchant,
        note = "通知自动识别",
        occurredAtMillis = debugInfo.postTimeMillis,
        source = NOTIFICATION_SOURCE_PREFIX + parsedPayment.channel.displayName,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = createdAtMillis,
        notificationFingerprint = fingerprint
    )
}
