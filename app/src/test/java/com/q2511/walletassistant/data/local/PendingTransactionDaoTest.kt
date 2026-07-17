package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PendingTransactionDaoTest {
    private lateinit var database: WalletDatabase
    private lateinit var pendingTransactionDao: PendingTransactionDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        pendingTransactionDao = database.pendingTransactionDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertPendingTransaction_canReadPendingListInLatestOrder() = runBlocking {
        pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "微信",
                amountCents = 1000,
                merchant = "较早商户",
                rawTitle = "微信支付",
                rawText = "你已支付 10.00 元",
                notificationPostTimeMillis = 1_700_000_000_000,
                createdAtMillis = 1_700_000_000_001
            )
        )
        pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "支付宝",
                amountCents = 2000,
                merchant = "较晚商户",
                rawTitle = "支付宝",
                rawText = "你已支付 20.00 元",
                notificationPostTimeMillis = 1_800_000_000_000,
                createdAtMillis = 1_800_000_000_001
            )
        )

        val pendingTransactions = pendingTransactionDao.observePending().first()

        assertEquals(2, pendingTransactionDao.pendingCount())
        assertEquals("较晚商户", pendingTransactions.first().merchant)
        assertEquals("较早商户", pendingTransactions.last().merchant)
    }

    @Test
    fun countSimilarPendingTransactions_detectsDuplicateInTimeWindow() = runBlocking {
        pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "招商银行",
                amountCents = 1905,
                merchant = "支付宝-上海欣达妮电子商务有限公司",
                rawTitle = "招商银行",
                rawText = "发生快捷支付扣款，人民币19.05",
                notificationPostTimeMillis = 1_800_000_000_000,
                createdAtMillis = 1_800_000_000_001
            )
        )

        val duplicateCount = pendingTransactionDao.countSimilarPendingTransactions(
            amountCents = 1905,
            startMillis = 1_799_999_999_000,
            endMillis = 1_800_000_001_000
        )
        val differentAmountCount = pendingTransactionDao.countSimilarPendingTransactions(
            amountCents = 350,
            startMillis = 1_799_999_999_000,
            endMillis = 1_800_000_001_000
        )

        assertEquals(1, duplicateCount)
        assertEquals(0, differentAmountCount)
    }

    @Test
    fun findById_existingId_returnsEntity() = runBlocking {
        val id = pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "微信",
                amountCents = 2850,
                merchant = "瑞幸咖啡",
                rawTitle = "微信支付",
                rawText = "已支付 ¥28.50",
                notificationPostTimeMillis = 1_800_000_000_000,
                createdAtMillis = 1_800_000_000_001
            )
        )

        val result = pendingTransactionDao.findById(id)

        assertNotNull(result)
        assertEquals(id, result!!.id)
        assertEquals("微信", result.channel)
        assertEquals(2850, result.amountCents)
        assertEquals("瑞幸咖啡", result.merchant)
    }

    @Test
    fun findById_nonExistingId_returnsNull() = runBlocking {
        val result = pendingTransactionDao.findById(99999)
        assertNull(result)
    }

    @Test
    fun update_markIsResolved_removesFromObservePending() = runBlocking {
        val id = pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "支付宝",
                amountCents = 5900,
                merchant = "麦当劳",
                rawTitle = "支付宝",
                rawText = "支付成功 ¥59.00",
                notificationPostTimeMillis = 1_800_000_000_000,
                createdAtMillis = 1_800_000_000_001
            )
        )

        // Before update: should be visible
        assertEquals(1, pendingTransactionDao.pendingCount())
        val pendingList = pendingTransactionDao.observePending().first()
        assertEquals(1, pendingList.size)

        // Mark as resolved
        val pending = pendingTransactionDao.findById(id)!!
        pendingTransactionDao.update(pending.copy(isResolved = true))

        // After update: should no longer be in observePending()
        assertEquals(0, pendingTransactionDao.pendingCount())
        assertTrue(pendingTransactionDao.observePending().first().isEmpty())

        // But still findable by id
        val updated = pendingTransactionDao.findById(id)
        assertNotNull(updated)
        assertTrue(updated!!.isResolved)
    }

    @Test
    fun delete_removesRecordCompletely() = runBlocking {
        val id = pendingTransactionDao.insert(
            PendingTransactionEntity(
                channel = "招商银行",
                amountCents = 1905,
                merchant = "测试商户",
                rawTitle = "招商银行",
                rawText = "快捷支付扣款 19.05",
                notificationPostTimeMillis = 1_800_000_000_000,
                createdAtMillis = 1_800_000_000_001
            )
        )

        assertEquals(1, pendingTransactionDao.pendingCount())

        val pending = pendingTransactionDao.findById(id)!!
        pendingTransactionDao.delete(pending)

        assertEquals(0, pendingTransactionDao.pendingCount())
        assertNull(pendingTransactionDao.findById(id))
    }
}
