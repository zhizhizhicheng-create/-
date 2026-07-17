package com.q2511.walletassistant.ui.budget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetScreenTest {
    @Test
    fun isValidMonth_acceptsYearMonthText() {
        assertTrue(isValidMonth("2026-06"))
        assertTrue(isValidMonth("2026-12"))
    }

    @Test
    fun isValidMonth_rejectsInvalidText() {
        assertFalse(isValidMonth(""))
        assertFalse(isValidMonth("2026-6"))
        assertFalse(isValidMonth("2026-13"))
    }
}
