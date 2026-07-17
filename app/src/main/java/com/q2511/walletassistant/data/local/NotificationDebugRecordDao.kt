package com.q2511.walletassistant.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDebugRecordDao {
    @Insert
    suspend fun insert(record: NotificationDebugRecordEntity)

    @Query("SELECT * FROM notification_debug_records ORDER BY createdAtMillis DESC LIMIT 500")
    suspend fun getRecent(): List<NotificationDebugRecordEntity>

    @Query("SELECT * FROM notification_debug_records ORDER BY createdAtMillis DESC LIMIT 500")
    fun observeRecent(): Flow<List<NotificationDebugRecordEntity>>

    @Query("DELETE FROM notification_debug_records WHERE createdAtMillis < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long)

    @Query("DELETE FROM notification_debug_records")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM notification_debug_records WHERE resultType = :resultType AND createdAtMillis >= :sinceMillis")
    suspend fun countByResultTypeSince(resultType: String, sinceMillis: Long): Int
}
