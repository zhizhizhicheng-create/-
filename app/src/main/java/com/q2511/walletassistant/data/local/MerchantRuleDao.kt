package com.q2511.walletassistant.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MerchantRuleDao {
    @Insert
    suspend fun insert(rule: MerchantRuleEntity): Long

    @Insert
    suspend fun insertAll(rules: List<MerchantRuleEntity>)

    @Update
    suspend fun update(rule: MerchantRuleEntity)

    @Delete
    suspend fun delete(rule: MerchantRuleEntity)

    @Query("DELETE FROM merchant_rules")
    suspend fun clear()

    @Query("SELECT * FROM merchant_rules ORDER BY priority DESC, id DESC")
    suspend fun getAll(): List<MerchantRuleEntity>

    @Query("SELECT * FROM merchant_rules ORDER BY priority DESC, id DESC")
    fun observeAllRules(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules WHERE isEnabled = 1 ORDER BY priority DESC, id DESC")
    fun observeActiveRules(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules WHERE isEnabled = 1 ORDER BY priority DESC, id DESC")
    suspend fun getActiveRules(): List<MerchantRuleEntity>

    @Query("SELECT * FROM merchant_rules WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): MerchantRuleEntity?

    @Query("SELECT COUNT(*) FROM merchant_rules WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int
}
