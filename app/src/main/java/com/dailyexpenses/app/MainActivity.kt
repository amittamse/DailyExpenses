package com.dailyexpenses.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.dailyexpenses.app.data.ExpenseDb
import com.dailyexpenses.app.model.Expense
import com.dailyexpenses.app.util.Categories
import com.dailyexpenses.app.util.Formatting
import com.dailyexpenses.app.util.Receipts
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var db: ExpenseDb
    private lateinit var listView: ListView
    private lateinit var monthLabel: TextView
    private lateinit var totalAmount: TextView
    private lateinit var dailyAvg: TextView
    private lateinit var expenseCount: TextView
    private lateinit var categoryContainer: LinearLayout
    private lateinit var noCategories: TextView

    private val adapter = ExpenseAdapter()
    private var expenses: List<Expense> = emptyList()

    private val viewCal: Calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        db = ExpenseDb(this)

        val header = layoutInflater.inflate(R.layout.header_dashboard, listViewParent(), false)
        monthLabel = header.findViewById(R.id.monthLabel)
        totalAmount = header.findViewById(R.id.totalAmount)
        dailyAvg = header.findViewById(R.id.dailyAvg)
        expenseCount = header.findViewById(R.id.expenseCount)
        categoryContainer = header.findViewById(R.id.categoryContainer)
        noCategories = header.findViewById(R.id.noCategories)

        header.findViewById<Button>(R.id.btnPrevMonth).setOnClickListener { shiftMonth(-1) }
        header.findViewById<Button>(R.id.btnNextMonth).setOnClickListener { shiftMonth(+1) }

        listView = findViewById(R.id.list)
        listView.addHeaderView(header, null, false)
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val expense = expenses.getOrNull(position - 1) ?: return@setOnItemClickListener
            editExpense(expense)
        }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            val expense = expenses.getOrNull(position - 1) ?: return@setOnItemLongClickListener true
            confirmDelete(expense)
            true
        }

        findViewById<TextView>(R.id.fab).setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        findViewById<TextView>(R.id.menuBtn).setOnClickListener { anchor ->
            val popup = android.widget.PopupMenu(this, anchor)
            popup.menu.add(0, 1, 0, R.string.yearly_overview)
            popup.setOnMenuItemClickListener {
                startActivity(Intent(this, YearlyActivity::class.java))
                true
            }
            popup.show()
        }
    }

    /** Dummy parent used only for inflating the header view. */
    private fun listViewParent(): LinearLayout = LinearLayout(this)

    override fun onResume() {
        super.onResume()
        loadMonth()
    }

    private fun shiftMonth(delta: Int) {
        viewCal.add(Calendar.MONTH, delta)
        loadMonth()
    }

    private fun loadMonth() {
        val year = viewCal.get(Calendar.YEAR)
        val month = viewCal.get(Calendar.MONTH)

        monthLabel.text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(viewCal.time)
        totalAmount.text = Formatting.money(db.totalForMonth(year, month))

        val count = db.countForMonth(year, month)
        expenseCount.text = "$count expense" + if (count == 1) "" else "s"

        // Days elapsed: up to today for the current month, full month otherwise.
        val now = Calendar.getInstance()
        val isCurrentMonth = now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == month
        val days = if (isCurrentMonth) now.get(Calendar.DAY_OF_MONTH) else daysInMonth(year, month)
        val total = db.totalForMonth(year, month)
        dailyAvg.text = "Avg ${Formatting.money(if (days > 0) total / days else 0.0)}/day"

        expenses = db.queryMonth(year, month)
        adapter.setItems(expenses)

        val totals = db.categoryTotals(year, month)
        categoryContainer.removeAllViews()
        noCategories.visibility = if (totals.isEmpty()) View.VISIBLE else View.GONE
        val maxTotal = totals.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1.0
        for ((categoryId, catTotal) in totals) {
            categoryContainer.addView(buildCategoryRow(categoryId, catTotal, maxTotal))
        }
    }

    private fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, month, 1, 12, 0, 0)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun buildCategoryRow(categoryId: String, catTotal: Double, maxTotal: Double): View {
        val row = layoutInflater.inflate(R.layout.item_category, categoryContainer, false)
        val category = Categories.byId(categoryId)
        row.findViewById<TextView>(R.id.catName).text = "${category.emoji}  ${category.name}"
        row.findViewById<TextView>(R.id.catAmount).text = Formatting.money(catTotal)

        val fill = row.findViewById<View>(R.id.barFill)
        val frac = (catTotal / maxTotal).coerceIn(0.0, 1.0)
        fill.post {
            val trackWidth = (fill.parent as View).width
            val lp = fill.layoutParams
            lp.width = (trackWidth * frac).toInt()
            fill.layoutParams = lp
        }
        val shape = GradientDrawable()
        shape.setColor(category.color)
        fill.background = shape
        return row
    }

    private fun editExpense(expense: Expense) {
        val intent = Intent(this, AddExpenseActivity::class.java)
        intent.putExtra(AddExpenseActivity.EXTRA_ID, expense.id)
        startActivity(intent)
    }

    private fun confirmDelete(expense: Expense) {
        val category = Categories.byId(expense.category)
        AlertDialog.Builder(this)
            .setTitle("Delete expense?")
            .setMessage(
                "${category.emoji} ${category.name}\n" +
                    "${Formatting.money(expense.amount)}" +
                    if (expense.note.isNotBlank()) "\n${expense.note}" else ""
            )
            .setPositiveButton("Delete") { _, _ ->
                Receipts.delete(expense.imagePath)
                db.delete(expense.id)
                loadMonth()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private inner class ExpenseAdapter : BaseAdapter() {
        private var items: List<Expense> = emptyList()
        private val dayFormat = SimpleDateFormat("d MMM", Locale.getDefault())

        fun setItems(list: List<Expense>) {
            items = list
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = items[position].id

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_expense, parent, false)
            val expense = items[position]
            val category = Categories.byId(expense.category)
            val cal = ExpenseDb.epochDayToCalendar(expense.epochDay)

            view.findViewById<TextView>(R.id.dateText).text = dayFormat.format(cal.time)
            view.findViewById<TextView>(R.id.titleText).text =
                "${category.emoji} ${category.name}" +
                    if (expense.imagePath != null) "  📎" else ""

            val sub = view.findViewById<TextView>(R.id.subText)
            if (expense.note.isNotBlank()) {
                sub.visibility = View.VISIBLE
                sub.text = expense.note
            } else {
                sub.visibility = View.GONE
            }

            view.findViewById<TextView>(R.id.amountText).text = Formatting.money(expense.amount)
            return view
        }
    }
}