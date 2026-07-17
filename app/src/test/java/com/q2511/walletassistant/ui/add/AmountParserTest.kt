package com.q2511.walletassistant.ui.add

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountParserTest {
    @Test
    fun parseAmountCents_convertsYuanToCents() {
        assertEquals(2850L, parseAmountCents("28.50"))
        assertEquals(100L, parseAmountCents("1"))
        assertEquals(199L, parseAmountCents("1.99"))
    }

    @Test
    fun parseAmountCents_rejectsInvalidAmount() {
        assertNull(parseAmountCents(""))
        assertNull(parseAmountCents("abc"))
        assertNull(parseAmountCents("0"))
        assertNull(parseAmountCents("-1"))
    }
}
