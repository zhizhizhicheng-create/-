package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategoryDaoTest {
    private lateinit var database: WalletDatabase
    private lateinit var categoryDao: CategoryDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryDao = database.categoryDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun upsertDefaultCategories_canReadThemBackInOrder() = runBlocking {
        categoryDao.upsertAll(DefaultCategories.items)

        val categories = categoryDao.getActiveCategories()
        val categoryNames = categories.map { it.name }

        assertEquals(DefaultCategories.items.size, categoryDao.count())
        assertEquals("饮食", categories.first().name)
        assertTrue(categoryNames.contains("零食"))
        assertTrue(categoryNames.contains("日常支出"))
        assertTrue(categoryNames.contains("其他"))
    }
}
