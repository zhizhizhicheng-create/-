package com.q2511.walletassistant.service.notification

import android.app.Notification
import android.os.Bundle
import android.service.notification.StatusBarNotification

data class NotificationDebugInfo(
    val packageName: String,
    val title: String?,
    val text: String?,
    val postTimeMillis: Long
) {
    fun toLogMessage(): String {
        return "package=$packageName, title=${title.orEmpty()}, text=${text.orEmpty()}, postTime=$postTimeMillis"
    }
}

fun buildNotificationDebugInfo(sbn: StatusBarNotification?): NotificationDebugInfo? {
    if (sbn == null) return null
    return buildNotificationDebugInfo(
        packageName = sbn.packageName,
        extras = sbn.notification?.extras,
        postTimeMillis = sbn.postTime,
        tickerText = sbn.notification?.tickerText
    )
}

fun buildNotificationDebugInfo(
    packageName: String,
    extras: Bundle?,
    postTimeMillis: Long,
    tickerText: CharSequence? = null
): NotificationDebugInfo {
    // 优先从标准 Extra 键读取
    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    val standardText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    // 兜底：BigTextStyle / MessagingStyle / InboxStyle 的通知文本
    val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
    val summaryText = extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
    val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
    val ticker = tickerText?.toString()

    // 取第一个非空的文本（按优先级）
    val text = listOfNotNull(standardText, bigText, summaryText, subText, ticker)
        .firstOrNull { it.isNotBlank() }

    return NotificationDebugInfo(
        packageName = packageName,
        title = title,
        text = text,
        postTimeMillis = postTimeMillis
    )
}
