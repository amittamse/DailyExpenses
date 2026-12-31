package com.dailyexpenses.app

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.dailyexpenses.app.data.ExpenseDb
import com.dailyexpenses.app.model.Expense
import com.dailyexpenses.app.util.Categories
import com.dailyexpenses.app.util.Receipts
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddExpenseActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "extra_id"
        private const val REQ_CAMERA = 101
        private const val REQ_GALLERY = 102
    }

    private lateinit var db: ExpenseDb
    private lateinit var amountInput: EditText
    private lateinit var noteInput: EditText
    private lateinit var dateText: TextView
    private lateinit var imagePreview: ImageView
    private lateinit var removeImage: TextView
    private lateinit var categoryChips: LinearLayout
    private lateinit var deleteBtn: Button
    private lateinit var saveBtn: Button
    private lateinit var toolbar: androidx.appcompat.widget.Toolbar

    private val cal: Calendar = Calendar.getInstance()
    private var selectedCategoryId: String = "food"
    private var imagePath: String? = null
    private var cameraCapturePath: String? = null
    private var editingId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_expense)

        db = ExpenseDb(this)
        editingId = intent.getLongExtra(EXTRA_ID, -1L)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.title = if (editingId != -1L) "Edit Expense" else "Add Expense"

        amountInput = findViewById(R.id.amountInput)
        noteInput = findViewById(R.id.noteInput)
        dateText = findViewById(R.id.dateText)
        imagePreview = findViewById(R.id.imagePreview)
        removeImage = findViewById(R.id.removeImage)
        categoryChips = findViewById(R.id.categoryChips)
        deleteBtn = findViewById(R.id.deleteBtn)
        saveBtn = findViewById(R.id.saveBtn)

        buildCategoryChips()
        updateDateText()
        dateText.setOnClickListener { pickDate() }

        findViewById<Button>(R.id.btnCamera).setOnClickListener { launchCamera() }
        findViewById<Button>(R.id.btnGallery).setOnClickListener { launchGallery() }
        imagePreview.setOnClickListener { openImageViewer() }
        removeImage.setOnClickListener { clearAttachment() }

        saveBtn.setOnClickListener { save() }

        if (editingId != -1L) {
            deleteBtn.visibility = android.view.View.VISIBLE
            deleteBtn.setOnClickListener { confirmDelete() }
            loadExisting()
        } else {
            amountInput.requestFocus()
        }
    }

    private fun buildCategoryChips() {
        for (category in Categories.all) {
            val chip = TextView(this).apply {
                text = "${category.emoji} ${category.name}"
                setTextColor(resources.getColorStateList(R.color.chip_text_color, theme))
                textSize = 14f
                setBackgroundResource(R.drawable.chip_bg)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                isClickable = true
                isSelected = category.id == selectedCategoryId
                setOnClickListener { selectedCategoryId = category.id; refreshChipSelection() }
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginEnd = dp(8)
            lp.bottomMargin = dp(8)
            categoryChips.addView(chip, lp)
        }
    }

    private fun refreshChipSelection() {
        for (i in 0 until categoryChips.childCount) {
            val chip = categoryChips.getChildAt(i)
            val category = Categories.all[i]
            chip.isSelected = category.id == selectedCategoryId
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun pickDate() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                cal.set(year, month, dayOfMonth, 12, 0, 0)
                updateDateText()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateText() {
        val today = ExpenseDb.todayEpochDay()
        val day = ExpenseDb.epochDayToCalendar(cal.timeInMillis / 86_400_000L).get(Calendar.DAY_OF_MONTH)
        val label = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(cal.time)
        dateText.text = if (ExpenseDb.calToEpochDay(cal) == today) "📅  Today" else "📅  $label"
    }

    private fun launchCamera() {
        try {
            val dir = File(cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            cameraCapturePath = file.absolutePath
            val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
            intent.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri)
            startActivityForResult(intent, REQ_CAMERA)
        } catch (e: Exception) {
            Toast.makeText(this, "No camera available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchGallery() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, REQ_GALLERY)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) {
            cameraCapturePath?.let { File(it).delete() }
            cameraCapturePath = null
            return
        }
        when (requestCode) {
            REQ_CAMERA -> {
                val path = cameraCapturePath
                cameraCapturePath = null
                if (path != null) {
                    val file = File(path)
                    if (file.exists() && file.length() > 0) {
                        val uri = Uri.fromFile(file)
                        val saved = Receipts.saveFromUri(this, uri)
                        file.delete()
                        setAttachment(saved)
                    }
                }
            }
            REQ_GALLERY -> {
                data?.data?.let { uri -> setAttachment(Receipts.saveFromUri(this, uri)) }
            }
        }
    }

    private fun setAttachment(path: String?) {
        if (path == null) {
            Toast.makeText(this, "Could not read that image", Toast.LENGTH_SHORT).show()
            return
        }
        val old = imagePath
        imagePath = path
        updateAttachmentUi()
        if (old != null && old != path) Receipts.delete(old)
    }

    private fun clearAttachment() {
        val old = imagePath
        imagePath = null
        updateAttachmentUi()
        if (old != null) Receipts.delete(old)
    }

    private fun updateAttachmentUi() {
        val path = imagePath
        if (path != null) {
            imagePreview.visibility = android.view.View.VISIBLE
            removeImage.visibility = android.view.View.VISIBLE
            imagePreview.setImageBitmap(loadSample(path))
        } else {
            imagePreview.visibility = android.view.View.GONE
            removeImage.visibility = android.view.View.GONE
        }
    }

    private fun openImageViewer() {
        val path = imagePath ?: return
        startActivity(Intent(this, ImageViewerActivity::class.java)
            .putExtra(ImageViewerActivity.EXTRA_PATH, path))
    }

    private fun loadSample(path: String): android.graphics.Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > 400) sample *= 2
            val realOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, realOpts)
        } catch (e: Exception) {
            null
        }
    }

    private fun loadExisting() {
        val expense = db.getById(editingId) ?: return
        amountInput.setText(if (expense.amount % 1.0 == 0.0)
            expense.amount.toLong().toString() else expense.amount.toString())
        noteInput.setText(expense.note)
        imagePath = expense.imagePath
        updateAttachmentUi()
        selectedCategoryId = expense.category
        refreshChipSelection()
        cal.timeInMillis = expense.epochDay * 86_400_000L
        updateDateText()
    }

    private fun save() {
        val raw = amountInput.text.toString().trim()
        val amount = raw.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            amountInput.error = "Enter a valid amount"
            amountInput.requestFocus()
            return
        }
        val epochDay = ExpenseDb.calToEpochDay(cal)
        val note = noteInput.text.toString().trim()

        if (editingId != -1L) {
            val existing = db.getById(editingId)
            db.update(
                Expense(
                    editingId, amount, selectedCategoryId, note, epochDay, imagePath
                )
            )
            if (existing != null && existing.imagePath != null && existing.imagePath != imagePath) {
                Receipts.delete(existing.imagePath)
            }
        } else {
            db.insert(Expense(0, amount, selectedCategoryId, note, epochDay, imagePath))
        }
        Toast.makeText(this, "Saved ✓", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete this expense?")
            .setMessage("This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                val existing = db.getById(editingId)
                Receipts.delete(existing?.imagePath)
                db.delete(editingId)
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}