package com.dailyexpenses.app.util

import java.util.Locale
import kotlin.math.abs

object Formatting {

    /** Formats an amount as Indian Rupee, dropping decimals when whole. */
    fun money(amount: Double): String {
        val pattern = if (abs(amount - amount.toLong()) < 0.005) "%,.0f" else "%,.2f"
        return "₹" + String.format(Locale.US, pattern, amount)
    }
}