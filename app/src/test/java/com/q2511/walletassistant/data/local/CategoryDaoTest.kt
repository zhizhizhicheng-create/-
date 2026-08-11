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

    @Test
    fun customCategory_isStoredAndIncludedInActiveCategories() = runBlocking {
        categoryDao.upsertAll(DefaultCategories.items)
        val customId = categoryDao.nextId()

        categoryDao.insert(
            CategoryEntity(
                id = customId,
                name = "宠物",
                iconText = "宠",
                colorHex = "#007AFF",
                sortOrder = 110,
                isDefault = false
            )
        )

        val categories = categoryDao.getActiveCategories()

        assertEquals(11L, customId)
        assertTrue(categories.any { it.id == customId && it.name == "宠物" && !it.isDefault })
    }

    @Test
    fun unusedCustomCategory_canBeDeleted() = runBlocking {
        categoryDao.upsertAll(DefaultCategories.items)
        val customId = categoryDao.nextId()
        categoryDao.insert(
            CategoryEntity(
                id = customId,
                name = "宠物",
                iconText = "宠",
                colorHex = "#007AFF",
                sortOrder = 110,
                isDefault = false
            )
        )

        categoryDao.deleteById(customId)

        assertTrue(categoryDao.getAll().none { it.id == customId })
    }
}
