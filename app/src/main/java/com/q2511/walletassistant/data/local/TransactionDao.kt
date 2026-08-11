package com.q2511.walletassistant.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun clear()

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions ORDER BY occurredAtMillis DESC, id DESC")
    fun observeAllByLatest(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY occurredAtMillis DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): TransactionEntity?

    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE source = :source
            AND amountCents = :amountCents
            AND IFNULL(merchant, '') = IFNULL(:merchant, '')
            AND occurredAtMillis BETWEEN :startMillis AND :endMillis
        """
    )
    suspend fun countSimilarTransactions(
        source: String,
        amountCents: Long,
        merchant: String?,
        startMillis: Long,
        endMillis: Long
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE source LIKE 'notification:%'
            AND (
                (notificationFingerprint IS NOT NULL AND notificationFingerprint = :fingerprint)
                OR
                (notificationFingerprint IS NULL AND amountCents = :amountCents
                 AND occurredAtMillis BETWEEN :startMillis AND :endMillis)
            )
        """
    )
    suspend fun countSimilarNotificationTransactions(
        amountCents: Long,
        startMillis: Long,
        endMillis: Long,
        fingerprint: String? = null
    ): Int
}
