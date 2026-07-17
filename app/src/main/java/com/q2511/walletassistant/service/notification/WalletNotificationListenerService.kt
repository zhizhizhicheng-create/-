package com.q2511.walletassistant.service.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.q2511.walletassistant.data.local.NotificationDebugRecordEntity
import com.q2511.walletassistant.data.local.WalletDatabase
import com.q2511.walletassistant.data.local.WalletDatabaseProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WalletNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveMutex = Mutex()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val debugInfo = buildNotificationDebugInfo(sbn) ?: return
        Log.d(TAG, debugInfo.toLogMessage())

        serviceScope.launch {
            val database = WalletDatabaseProvider.getDatabase(this@WalletNotificationListenerService)
            val userRules = runCatching {
                database.merchantRuleDao().getActiveRules()
            }.getOrDefault(emptyList())

            parsePaymentNotification(debugInfo, userRules)?.let { parsedPayment ->
                Log.d(TAG, "parsedPayment=${parsedPayment.toLogMessage()}")
                saveNotificationDebugRecord(
                    database = database,
                    debugInfo = debugInfo,
                    parsedPayment = parsedPayment
                )
                if (shouldAutoSaveTransaction(parsedPayment)) {
                    saveAutoTransaction(
                        parsedPayment = parsedPayment,
                        debugInfo = debugInfo,
                        database = database
                    )
                } else if (shouldCreatePendingTransaction(parsedPayment)) {
                    savePendingTransaction(
                        parsedPayment = parsedPayment,
                        debugInfo = debugInfo,
                        database = database
                    )
                }
            } ?: run {
                // 来自已支持的支付渠道但解析失败 → 输出诊断日志
                if (paymentChannelOf(debugInfo.packageName) != null) {
                    val combined = combineNotificationText(debugInfo)
                    val hasExpense = isExpensePaymentText(combined)
                    val hasAmount = parsePaymentAmountCents(combined)
                    Log.w(TAG, "parseFailed: package=${debugInfo.packageName}, " +
                        "title=${debugInfo.title.orEmpty()}, text=${debugInfo.text.orEmpty()}, " +
                        "combinedLen=${combined.length}, hasExpense=$hasExpense, hasAmount=${hasAmount != null}")
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun savePendingTransaction(
        parsedPayment: ParsedPaymentNotification,
        debugInfo: NotificationDebugInfo,
        database: WalletDatabase
    ) {
        serviceScope.launch {
            saveMutex.withLock {
                runCatching {
                    val pendingTransaction = buildPendingTransaction(
                        parsedPayment = parsedPayment,
                        debugInfo = debugInfo,
                        createdAtMillis = System.currentTimeMillis()
                    )
                    if (!hasSimilarNotificationRecord(
                            database = database,
                            amountCents = pendingTransaction.amountCents,
                            occurredAtMillis = pendingTransaction.notificationPostTimeMillis,
                            orderNumber = pendingTransaction.orderNumber
                        )
                    ) {
                        database.pendingTransactionDao().insert(pendingTransaction)
                        true
                    } else {
                        false
                    }
                }.onSuccess { saved ->
                    Log.d(TAG, "pendingTransactionSaved=$saved")
                }.onFailure { throwable ->
                    Log.w(TAG, "pendingTransactionSaved=false", throwable)
                }
            }
        }
    }

    private fun saveAutoTransaction(
        parsedPayment: ParsedPaymentNotification,
        debugInfo: NotificationDebugInfo,
        database: WalletDatabase
    ) {
        serviceScope.launch {
            saveMutex.withLock {
                runCatching {
                    val transaction = buildAutoSavedTransaction(
                        parsedPayment = parsedPayment,
                        debugInfo = debugInfo,
                        createdAtMillis = System.currentTimeMillis()
                    )
                    if (!hasSimilarNotificationRecord(
                            database = database,
                            amountCents = transaction.amountCents,
                            occurredAtMillis = transaction.occurredAtMillis,
                            fingerprint = transaction.notificationFingerprint
                        )
                    ) {
                        database.transactionDao().insert(transaction)
                        true
                    } else {
                        false
                    }
                }.onSuccess { saved ->
                    Log.d(TAG, "autoTransactionSaved=$saved")
                }.onFailure { throwable ->
                    Log.w(TAG, "autoTransactionSaved=false", throwable)
                }
            }
        }
    }

    private suspend fun hasSimilarNotificationRecord(
        database: WalletDatabase,
        amountCents: Long,
        occurredAtMillis: Long,
        fingerprint: String? = null,
        orderNumber: String? = null
    ): Boolean {
        val startMillis = occurredAtMillis - NOTIFICATION_DUPLICATE_WINDOW_MILLIS
        val endMillis = occurredAtMillis + NOTIFICATION_DUPLICATE_WINDOW_MILLIS
        val savedTransactionCount = database.transactionDao().countSimilarNotificationTransactions(
            amountCents = amountCents,
            startMillis = startMillis,
            endMillis = endMillis,
            fingerprint = fingerprint
        )
        val pendingTransactionCount = database.pendingTransactionDao().countSimilarPendingTransactions(
            amountCents = amountCents,
            startMillis = startMillis,
            endMillis = endMillis,
            orderNumber = orderNumber
        )
        return savedTransactionCount + pendingTransactionCount > 0
    }

    private suspend fun saveNotificationDebugRecord(
        database: WalletDatabase,
        debugInfo: NotificationDebugInfo,
        parsedPayment: ParsedPaymentNotification
    ) {
        runCatching {
            val combinedText = combineNotificationText(debugInfo)
            val record = NotificationDebugRecordEntity(
                packageName = debugInfo.packageName,
                channel = parsedPayment.channel.displayName,
                resultType = if (parsedPayment.suggestedCategory != null) "AutoSaved" else "PendingConfirmation",
                reason = if (parsedPayment.suggestedCategory != null)
                    "已识别金额、商户和分类，可自动加入账单"
                else
                    "已识别金额，但商户没有匹配到分类规则",
                amountCents = parsedPayment.amountCents,
                merchant = parsedPayment.merchant,
                orderNumber = parseOrderNumber(combinedText),
                rawTitle = debugInfo.title,
                rawText = debugInfo.text,
                createdAtMillis = System.currentTimeMillis()
            )
            database.notificationDebugRecordDao().insert(record)
            database.notificationDebugRecordDao().deleteOlderThan(
                System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
            )
        }.onFailure { throwable ->
            Log.w(TAG, "saveNotificationDebugRecord failed", throwable)
        }
    }

    companion object {
        private const val TAG = "WalletNotification"
    }
}
