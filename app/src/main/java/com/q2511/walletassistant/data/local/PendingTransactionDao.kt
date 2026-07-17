package com.q2511.walletassistant.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingTransactionDao {
    @Insert
    suspend fun insert(pendingTransaction: PendingTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pendingTransactions: List<PendingTransactionEntity>)

    @Query("SELECT * FROM pending_transactions ORDER BY notificationPostTimeMillis DESC, id DESC")
    suspend fun getAll(): List<PendingTransactionEntity>

    @Query("DELETE FROM pending_transactions")
    suspend fun clear()

    @Update
    suspend fun update(pendingTransaction: PendingTransactionEntity)

    @Delete
    suspend fun delete(pendingTransaction: PendingTransactionEntity)

    @Query("SELECT * FROM pending_transactions WHERE id = :id")
    suspend fun findById(id: Long): PendingTransactionEntity?

    @Query("SELECT * FROM pending_transactions WHERE isResolved = 0 ORDER BY notificationPostTimeMillis DESC, id DESC")
    fun observePending(): Flow<List<PendingTransactionEntity>>

    @Query("SELECT COUNT(*) FROM pending_transactions WHERE isResolved = 0")
    suspend fun pendingCount(): Int

    @Query(
        """
        SELECT COUNT(*) FROM pending_transactions
        WHERE isResolved = 0
            AND (
                (orderNumber IS NOT NULL AND orderNumber = :orderNumber)
                OR
                (orderNumber IS NULL AND amountCents = :amountCents
                 AND notificationPostTimeMillis BETWEEN :startMillis AND :endMillis)
            )
        """
    )
    suspend fun countSimilarPendingTransactions(
        amountCents: Long,
        startMillis: Long,
        endMillis: Long,
        orderNumber: String? = null
    ): Int
}
