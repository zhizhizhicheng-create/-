package com.q2511.walletassistant.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationAccessTest {
    @Test
    fun isNotificationListenerEnabled_returnsTrueWhenComponentMatches() {
        val enabledListeners = "com.other/.OtherService:" +
            "com.q2511.walletassistant/com.q2511.walletassistant.service.notification.WalletNotificationListenerService"

        assertTrue(
            isNotificationListenerEnabled(
                enabledListeners = enabledListeners,
                expectedPackageName = "com.q2511.walletassistant",
                expectedClassName = "com.q2511.walletassistant.service.notification.WalletNotificationListenerService"
            )
        )
    }

    @Test
    fun isNotificationListenerEnabled_returnsFalseWhenComponentDoesNotMatch() {
        assertFalse(
            isNotificationListenerEnabled(
                enabledListeners = "com.other/.OtherService",
                expectedPackageName = "com.q2511.walletassistant",
                expectedClassName = "com.q2511.walletassistant.service.notification.WalletNotificationListenerService"
            )
        )
        assertFalse(
            isNotificationListenerEnabled(
                enabledListeners = null,
                expectedPackageName = "com.q2511.walletassistant",
                expectedClassName = "com.q2511.walletassistant.service.notification.WalletNotificationListenerService"
            )
        )
    }
}
