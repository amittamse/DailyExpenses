package com.dailyexpenses.app.util

import android.graphics.Color

data class Category(
    val id: String,
    val emoji: String,
    val name: String,
    val color: Int
)

object Categories {
    val all = listOf(
        Category("food", "🍔", "Food & Dining", 0xFFEF5350.toInt()),
        Category("groceries", "🛒", "Groceries", 0xFF66BB6A.toInt()),
        Category("transport", "🚌", "Transport", 0xFF42A5F5.toInt()),
        Category("bills", "🧾", "Bills & Utilities", 0xFFAB47BC.toInt()),
        Category("health", "💊", "Health", 0xFF26C6DA.toInt()),
        Category("entertainment", "🎬", "Entertainment", 0xFFFFA726.toInt()),
        Category("shopping", "🛍️", "Shopping", 0xFFEC407A.toInt()),
        Category("education", "📚", "Education", 0xFF5C6BC0.toInt()),
        Category("gifts", "🎁", "Gifts", 0xFF8D6E63.toInt()),
        Category("other", "📦", "Other", 0xFF78909C.toInt())
    )

    private val byId = all.associateBy { it.id }

    fun byId(id: String): Category = byId[id] ?: all.last()
}