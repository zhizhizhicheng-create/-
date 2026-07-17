package com.q2511.walletassistant.ui.transactions

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionFormattersTest {
    @Test
    fun formatAmountYuan_keepsTwoDecimalPlaces() {
        assertEquals("28.50", formatAmountYuan(2850))
        assertEquals("1.00", formatAmountYuan(100))
        assertEquals("0.05", formatAmountYuan(5))
        assertEquals("-0.50", formatAmountYuan(-50))
    }
}
