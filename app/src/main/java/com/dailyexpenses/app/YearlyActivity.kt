package com.dailyexpenses.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.dailyexpenses.app.data.ExpenseDb
import com.dailyexpenses.app.util.Categories
import com.dailyexpenses.app.util.Formatting
import java.util.Calendar

/** Yearly overview: total for a year + per-category totals. */
class YearlyActivity : AppCompatActivity() {

    private lateinit var db: ExpenseDb
    private lateinit var yearLabel: TextView
    private lateinit var yearTotal: TextView
    private lateinit var yearCount: TextView
    private lateinit var container: LinearLayout
    private lateinit var emptyText: TextView

    private var year: Int = Calendar.getInstance().get(Calendar.YEAR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_yearly)

        db = ExpenseDb(this)
        yearLabel = findViewById(R.id.yearLabel)
        yearTotal = findViewById(R.id.yearTotal)
        yearCount = findViewById(R.id.yearCount)
        container = findViewById(R.id.yearCategoryContainer)
        emptyText = findViewById(R.id.yearEmpty)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnPrevYear).setOnClickListener { shiftYear(-1) }
        findViewById<Button>(R.id.btnNextYear).setOnClickListener { shiftYear(+1) }

        load()
    }

    private fun shiftYear(delta: Int) {
        year += delta
        load()
    }

    private fun load() {
        yearLabel.text = year.toString()
        yearTotal.text = Formatting.money(db.totalForYear(year))

        val count = db.countForYear(year)
        yearCount.text = "$count expense" + if (count == 1) "" else "s"

        val totals = db.categoryTotalsForYear(year)
        container.removeAllViews()
        emptyText.visibility = if (totals.isEmpty()) View.VISIBLE else View.GONE

        val maxTotal = totals.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1.0
        for ((categoryId, catTotal) in totals) {
            container.addView(buildCategoryRow(categoryId, catTotal, maxTotal))
        }
    }

    private fun buildCategoryRow(categoryId: String, catTotal: Double, maxTotal: Double): View {
        val row = layoutInflater.inflate(R.layout.item_category, container, false)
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
        val shape = android.graphics.drawable.GradientDrawable()
        shape.setColor(category.color)
        fill.background = shape
        return row
    }
}