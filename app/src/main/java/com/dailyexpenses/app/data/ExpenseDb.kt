package com.dailyexpenses.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.dailyexpenses.app.model.Expense
import java.util.Calendar
import java.util.GregorianCalendar

class ExpenseDb(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                category TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                epoch_day INTEGER NOT NULL,
                image_path TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_epoch_day ON expenses(epoch_day)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here.
    }

    fun insert(expense: Expense): Long {
        val values = ContentValues().apply {
            put("amount", expense.amount)
            put("category", expense.category)
            put("note", expense.note)
            put("epoch_day", expense.epochDay)
            put("image_path", expense.imagePath)
        }
        return writableDatabase.insert("expenses", null, values)
    }

    fun update(expense: Expense) {
        val values = ContentValues().apply {
            put("amount", expense.amount)
            put("category", expense.category)
            put("note", expense.note)
            put("epoch_day", expense.epochDay)
            put("image_path", expense.imagePath)
        }
        writableDatabase.update("expenses", values, "id = ?", arrayOf(expense.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("expenses", "id = ?", arrayOf(id.toString()))
    }

    fun getById(id: Long): Expense? {
        readableDatabase.query(
            "expenses", null, "id = ?", arrayOf(id.toString()), null, null, null
        ).use { c ->
            return if (c.moveToFirst()) c.toExpense() else null
        }
    }

    /** Expenses for the given month (0-based month), newest first. */
    fun queryMonth(year: Int, month: Int): List<Expense> {
        val (start, end) = monthBounds(year, month)
        readableDatabase.query(
            "expenses", null, "epoch_day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString()),
            null, null, "epoch_day DESC, id DESC"
        ).use { c ->
            val out = ArrayList<Expense>()
            while (c.moveToNext()) out.add(c.toExpense())
            return out
        }
    }

    /** Category totals for a month, largest first. */
    fun categoryTotals(year: Int, month: Int): List<Pair<String, Double>> {
        val (start, end) = monthBounds(year, month)
        readableDatabase.rawQuery(
            "SELECT category, SUM(amount) AS total FROM expenses " +
                "WHERE epoch_day BETWEEN ? AND ? GROUP BY category ORDER BY total DESC",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            val out = ArrayList<Pair<String, Double>>()
            while (c.moveToNext()) out.add(c.getString(0) to c.getDouble(1))
            return out
        }
    }

    fun totalForMonth(year: Int, month: Int): Double {
        val (start, end) = monthBounds(year, month)
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE epoch_day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getDouble(0) else 0.0
        }
    }

    /** [firstEpochDay, lastEpochDay] for a calendar year. */
    fun yearBounds(year: Int): LongArray {
        val first = GregorianCalendar(year, 0, 1, 12, 0, 0)
        val last = GregorianCalendar(year, 11, 31, 12, 0, 0)
        return longArrayOf(first.getTimeInMillis() / 86_400_000L, last.getTimeInMillis() / 86_400_000L)
    }

    /** Category totals for a calendar year, largest first. */
    fun categoryTotalsForYear(year: Int): List<Pair<String, Double>> {
        val (start, end) = yearBounds(year)
        readableDatabase.rawQuery(
            "SELECT category, SUM(amount) AS total FROM expenses " +
                "WHERE epoch_day BETWEEN ? AND ? GROUP BY category ORDER BY total DESC",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            val out = ArrayList<Pair<String, Double>>()
            while (c.moveToNext()) out.add(c.getString(0) to c.getDouble(1))
            return out
        }
    }

    fun totalForYear(year: Int): Double {
        val (start, end) = yearBounds(year)
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE epoch_day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getDouble(0) else 0.0
        }
    }

    fun countForYear(year: Int): Int {
        val (start, end) = yearBounds(year)
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM expenses WHERE epoch_day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun countForMonth(year: Int, month: Int): Int {
        val (start, end) = monthBounds(year, month)
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM expenses WHERE epoch_day BETWEEN ? AND ?",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    private fun android.database.Cursor.toExpense(): Expense {
        val id = getLong(getColumnIndexOrThrow("id"))
        val amount = getDouble(getColumnIndexOrThrow("amount"))
        val category = getString(getColumnIndexOrThrow("category"))
        val note = getString(getColumnIndexOrThrow("note"))
        val epochDay = getLong(getColumnIndexOrThrow("epoch_day"))
        val imageIdx = getColumnIndex("image_path")
        val imagePath = if (imageIdx >= 0 && !isNull(imageIdx)) getString(imageIdx) else null
        return Expense(id, amount, category, note, epochDay, imagePath)
    }

    companion object {
        private const val DATABASE_NAME = "expenses.db"
        private const val DATABASE_VERSION = 1

        /** [firstEpochDay, lastEpochDay] for a month. Month is 0-based (Calendar.MONTH). */
        fun monthBounds(year: Int, month: Int): LongArray {
            val first = GregorianCalendar(year, month, 1, 12, 0, 0)
            val last = GregorianCalendar(year, month, 1, 12, 0, 0)
            last.set(Calendar.DAY_OF_MONTH, last.getActualMaximum(Calendar.DAY_OF_MONTH))
            return longArrayOf(first.timeInMillis / 86_400_000L, last.timeInMillis / 86_400_000L)
        }

        fun todayEpochDay(): Long =
            GregorianCalendar().getTimeInMillis() / 86_400_000L

        /** Converts a Calendar's date part to an epoch-day number. */
        fun calToEpochDay(cal: Calendar): Long {
            val noon = GregorianCalendar(
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH), 12, 0, 0
            )
            return noon.getTimeInMillis() / 86_400_000L
        }

        fun epochDayToCalendar(epochDay: Long): Calendar {
            val cal = Calendar.getInstance()
            cal.timeInMillis = epochDay * 86_400_000L
            cal.set(Calendar.HOUR_OF_DAY, 12)
            cal.set(Calendar.MINUTE, 0)
            return cal
        }
    }
}