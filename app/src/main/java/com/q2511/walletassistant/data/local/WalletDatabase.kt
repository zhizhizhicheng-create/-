package com.q2511.walletassistant.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        PendingTransactionEntity::class,
        MerchantRuleEntity::class,
        NotificationDebugRecordEntity::class
    ],
    version = 11,
    exportSchema = true
)
abstract class WalletDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun pendingTransactionDao(): PendingTransactionDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun notificationDebugRecordDao(): NotificationDebugRecordDao

    /**
     * 在单个事务内完成「确认入账」：insert 正式交易 + update 待确认标记为已处理。
     *
     * 原子性保证：insert 和 update 要么都成功，要么都失败回滚。
     */
    @Transaction
    suspend fun confirmPendingTransaction(
        transaction: TransactionEntity,
        pendingId: Long
    ) {
        transactionDao().insert(transaction)
        pendingTransactionDao().findById(pendingId)?.let {
            pendingTransactionDao().update(it.copy(isResolved = true))
        }
    }

    /**
     * 覆盖式恢复：先清空全部 6 张表，再按顺序导入备份数据。
     *
     * 整个过程在单个数据库事务内执行：任意一步抛异常，事务自动回滚。
     */
    @Transaction
    suspend fun replaceAll(data: BackupData) {
        transactionDao().clear()
        categoryDao().clear()
        budgetDao().clear()
        pendingTransactionDao().clear()
        merchantRuleDao().clear()
        notificationDebugRecordDao().clear()

        categoryDao().upsertAll(data.categories)
        budgetDao().upsertAll(data.budgets)
        transactionDao().insertAll(data.transactions)
        pendingTransactionDao().insertAll(data.pendingTransactions)
        merchantRuleDao().insertAll(data.merchantRules)
    }

    companion object {
        const val DATABASE_NAME = "wallet_assistant.db"
    }
}

