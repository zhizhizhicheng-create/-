package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WalletDatabaseTest {
    private lateinit var database: WalletDatabase
    private lateinit var transactionDao: TransactionDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        transactionDao = database.transactionDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertTransaction_canReadItBack() = runBlocking {
        val transactionId = transactionDao.insert(
            TransactionEntity(
                amountCents = 2590,
                merchant = "测试餐厅",
                note = "阶段 3 数据库测试",
                occurredAtMillis = 1_800_000_000_000,
                source = "manual"
            )
        )

        val saved = transactionDao.findById(transactionId)

        assertNotNull(saved)
        assertEquals(1, transactionDao.count())
        assertEquals(2590L, saved?.amountCents)
        assertEquals("测试餐厅", saved?.merchant)
    }

    @Test
    fun observeAllByLatest_returnsNewestTransactionFirst() = runBlocking {
        transactionDao.insert(
            TransactionEntity(
                amountCents = 1000,
                merchant = "较早交易",
                occurredAtMillis = 1_700_000_000_000,
                source = "manual"
            )
        )
        transactionDao.insert(
            TransactionEntity(
                amountCents = 2000,
                merchant = "较晚交易",
                occurredAtMillis = 1_800_000_000_000,
                source = "manual"
            )
        )

        val transactions = transactionDao.observeAllByLatest().first()

        assertEquals("较晚交易", transactions.first().merchant)
        assertEquals("较早交易", transactions.last().merchant)
    }

    @Test
    fun updateTransaction_changesSavedValues() = runBlocking {
        val transactionId = transactionDao.insert(
            TransactionEntity(
                amountCents = 2590,
                categoryId = 1,
                merchant = "原商户",
                note = "原备注",
                occurredAtMillis = 1_800_000_000_000,
                source = "manual"
            )
        )
        val original = requireNotNull(transactionDao.findById(transactionId))

        transactionDao.update(
            original.copy(
                amountCents = 3590,
                categoryId = 2,
                merchant = "新商户",
                note = "新备注",
                updatedAtMillis = 1_800_000_000_001
            )
        )

        val updated = transactionDao.findById(transactionId)

        assertEquals(3590L, updated?.amountCents)
        assertEquals(2L, updated?.categoryId)
        assertEquals("新商户", updated?.merchant)
        assertEquals("新备注", updated?.note)
    }

    @Test
    fun deleteTransaction_removesSelectedTransaction() = runBlocking {
        val keptId = transactionDao.insert(
            TransactionEntity(
                amountCents = 1000,
                merchant = "保留交易",
                occurredAtMillis = 1_800_000_000_000,
                source = "manual"
            )
        )
        val deletedId = transactionDao.insert(
            TransactionEntity(
                amountCents = 2000,
                merchant = "删除交易",
                occurredAtMillis = 1_800_000_000_001,
                source = "manual"
            )
        )
        val selected = requireNotNull(transactionDao.findById(deletedId))

        transactionDao.delete(selected)

        assertEquals(1, transactionDao.count())
        assertNotNull(transactionDao.findById(keptId))
        assertEquals(null, transactionDao.findById(deletedId))
    }

    @Test
    fun countSimilarTransactions_detectsDuplicateNotificationTransaction() = runBlocking {
        transactionDao.insert(
            TransactionEntity(
                amountCents = 2850,
                categoryId = 1,
                merchant = "沙县小吃",
                occurredAtMillis = 1_800_000_000_000,
                source = "notification:微信"
            )
        )

        val duplicateCount = transactionDao.countSimilarTransactions(
            source = "notification:微信",
            amountCents = 2850,
            merchant = "沙县小吃",
            startMillis = 1_799_999_999_000,
            endMillis = 1_800_000_001_000
        )
        val differentMerchantCount = transactionDao.countSimilarTransactions(
            source = "notification:微信",
            amountCents = 2850,
            merchant = "其他商户",
            startMillis = 1_799_999_999_000,
            endMillis = 1_800_000_001_000
        )

        assertEquals(1, duplicateCount)
        assertEquals(0, differentMerchantCount)
    }

    @Test
    fun countSimilarNotificationTransactions_detectsDuplicateAcrossNotificationSources() = runBlocking {
        transactionDao.insert(
            TransactionEntity(
                amountCents = 1905,
                categoryId = 5,
                merchant = "支付宝-上海欣达妮电子商务有限公司",
                occurredAtMillis = 1_800_000_000_000,
                source = "notification:招商银行"
            )
        )
        transactionDao.insert(
            TransactionEntity(
                amountCents = 1905,
                categoryId = 5,
                merchant = "手动记录",
                occurredAtMillis = 1_800_000_000_010,
                source = "manual"
            )
        )

        val duplicateCount = transactionDao.countSimilarNotificationTransactions(
            amountCents = 1905,
            startMillis = 1_799_999_999_000,
            endMillis = 1_800_000_001_000
        )
        val outsideWindowCount = transactionDao.countSimilarNotificationTransactions(
            amountCents = 1905,
            startMillis = 1_800_000_010_000,
            endMillis = 1_800_000_020_000
        )

        assertEquals(1, duplicateCount)
        assertEquals(0, outsideWindowCount)
    }
}
