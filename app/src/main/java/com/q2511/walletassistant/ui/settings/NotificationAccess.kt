package com.q2511.walletassistant.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.q2511.walletassistant.service.notification.WalletNotificationListenerService

fun isNotificationAccessEnabled(context: Context): Boolean {
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    val componentName = ComponentName(
        context,
        WalletNotificationListenerService::class.java
    )
    return isNotificationListenerEnabled(
        enabledListeners = enabledListeners,
        expectedPackageName = componentName.packageName,
        expectedClassName = componentName.className
    )
}

fun isNotificationListenerEnabled(
    enabledListeners: String?,
    expectedPackageName: String,
    expectedClassName: String
): Boolean {
    if (enabledListeners.isNullOrBlank()) return false

    return enabledListeners
        .split(':')
        .any { flattenedName ->
            notificationListenerMatches(
                flattenedName = flattenedName,
                expectedPackageName = expectedPackageName,
                expectedClassName = expectedClassName
            )
        }
}

private fun notificationListenerMatches(
    flattenedName: String,
    expectedPackageName: String,
    expectedClassName: String
): Boolean {
    val separatorIndex = flattenedName.indexOf('/')
    if (separatorIndex <= 0 || separatorIndex == flattenedName.lastIndex) return false

    val packageName = flattenedName.substring(0, separatorIndex)
    val classPart = flattenedName.substring(separatorIndex + 1)
    val className = if (classPart.startsWith(".")) {
        packageName + classPart
    } else {
        classPart
    }

    return packageName == expectedPackageName && className == expectedClassName
}

fun notificationListenerSettingsIntent(): Intent {
    return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}
