package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BudgetDaoTest {
    private lateinit var database: WalletDatabase
    private lateinit var budgetDao: BudgetDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        budgetDao = database.budgetDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun upsertBudget_canReadItBackByMonthAndCategory() = runBlocking {
        budgetDao.upsert(
            BudgetEntity(
                month = "2026-06",
                categoryId = 1,
                amountCents = 150_000,
                updatedAtMillis = 1_800_000_000_000
            )
        )

        val budget = budgetDao.findByMonthAndCategory("2026-06", 1)

        assertEquals(150_000L, budget?.amountCents)
        assertEquals(1, budgetDao.getByMonth("2026-06").size)
        assertNull(budgetDao.findByMonthAndCategory("2026-07", 1))
    }

    @Test
    fun upsertBudget_replacesSameMonthAndCategory() = runBlocking {
        budgetDao.upsert(
            BudgetEntity(
                month = "2026-06",
                categoryId = 1,
                amountCents = 150_000,
                updatedAtMillis = 1_800_000_000_000
            )
        )
        budgetDao.upsert(
            BudgetEntity(
                month = "2026-06",
                categoryId = 1,
                amountCents = 180_000,
                updatedAtMillis = 1_800_000_000_001
            )
        )

        val budgets = budgetDao.getByMonth("2026-06")

        assertEquals(1, budgets.size)
        assertEquals(180_000L, budgets.first().amountCents)
    }
}
