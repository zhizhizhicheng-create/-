package com.q2511.walletassistant.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(budgets: List<BudgetEntity>)

    @Query("SELECT * FROM budgets ORDER BY month ASC, categoryId ASC")
    suspend fun getAll(): List<BudgetEntity>

    @Query("DELETE FROM budgets")
    suspend fun clear()

    @Query("SELECT * FROM budgets WHERE month = :month AND categoryId = :categoryId LIMIT 1")
    suspend fun findByMonthAndCategory(month: String, categoryId: Long): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE month = :month ORDER BY categoryId ASC")
    suspend fun getByMonth(month: String): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE month = :month ORDER BY categoryId ASC")
    fun observeByMonth(month: String): Flow<List<BudgetEntity>>

    @Query("SELECT COUNT(*) FROM budgets WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int
}
