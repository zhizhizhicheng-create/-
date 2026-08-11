package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MerchantRuleDaoTest {
    private lateinit var database: WalletDatabase
    private lateinit var merchantRuleDao: MerchantRuleDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        merchantRuleDao = database.merchantRuleDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun disabledRule_remainsVisibleInAllRulesButIsExcludedFromRecognitionRules() = runBlocking {
        val id = merchantRuleDao.insert(
            MerchantRuleEntity(
                keyword = "测试商户",
                categoryId = 1,
                isEnabled = true,
                createdAtMillis = 0
            )
        )
        val rule = merchantRuleDao.findById(id)!!

        merchantRuleDao.update(rule.copy(isEnabled = false))

        val allRules = merchantRuleDao.observeAllRules().first()
        val activeRules = merchantRuleDao.getActiveRules()
        assertEquals(1, allRules.size)
        assertFalse(allRules.single().isEnabled)
        assertTrue(activeRules.isEmpty())
    }
}
