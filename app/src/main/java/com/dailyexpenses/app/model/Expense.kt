package com.dailyexpenses.app.model

/**
 * A single expense record.
 * [epochDay] = days since 1970-01-01 (local time), computed via the noon-trick
 * so that filtering by month is timezone-safe.
 */
data class Expense(
    val id: Long = 0,
    val amount: Double,
    val category: String,
    val note: String = "",
    val epochDay: Long,
    val imagePath: String? = null
)