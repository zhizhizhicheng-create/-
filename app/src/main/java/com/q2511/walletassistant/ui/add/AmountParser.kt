package com.q2511.walletassistant.ui.add

import java.math.BigDecimal
import java.math.RoundingMode

fun parseAmountCents(input: String): Long? {
    val normalized = input.trim()
    if (normalized.isBlank()) return null

    return runCatching {
        val amount = BigDecimal(normalized)
        if (amount <= BigDecimal.ZERO) return null
        amount.movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }.getOrNull()
}
