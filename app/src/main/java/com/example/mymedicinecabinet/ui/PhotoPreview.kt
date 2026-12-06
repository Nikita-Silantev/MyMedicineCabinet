package com.example.mymedicinecabinet.ui

import android.graphics.BitmapFactory
import android.widget.ImageView
import androidx.core.view.isVisible

object PhotoPreview {
    fun show(imageView: ImageView, path: String?) {
        imageView.isVisible = !path.isNullOrBlank()
        if (path.isNullOrBlank()) return
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        imageView.setImageBitmap(bitmap)
        if (bitmap == null) imageView.isVisible = false
    }
}
