package com.dailyexpenses.app

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class ImageViewerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PATH = "extra_path"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_viewer)

        val path = intent.getStringExtra(EXTRA_PATH)
        val image = findViewById<ImageView>(R.id.fullImage)

        if (path != null) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > 2000) sample *= 2
            val realOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, realOpts)?.let { image.setImageBitmap(it) }
        }

        image.setOnClickListener { finish() }
    }
}