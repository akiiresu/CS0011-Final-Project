package com.example.finalproject

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import java.io.File
import java.io.FileOutputStream

object ProfileAvatar {
    private fun file(context: Context, role: String) = File(context.filesDir, "avatar_" + role + ".image")
    fun save(context: Context, role: String, uri: Uri): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            input.use { source ->
                FileOutputStream(file(context, role)).use { output -> source.copyTo(output) }
            }
            true
        } catch (_: Exception) { false }
    }
    fun show(context: Context, role: String, image: ImageView, fallback: TextView) {
        val saved = file(context, role)
        if (!saved.exists()) { image.visibility = View.GONE; fallback.visibility = View.VISIBLE; return }
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(saved.absolutePath, bounds)
            val scaled = BitmapFactory.Options()
            while (bounds.outWidth / scaled.inSampleSize > 512 || bounds.outHeight / scaled.inSampleSize > 512) scaled.inSampleSize *= 2
            val bitmap = BitmapFactory.decodeFile(saved.absolutePath, scaled) ?: error("Unsupported image")
            image.setImageBitmap(bitmap); image.clipToOutline = true
            image.visibility = View.VISIBLE; fallback.visibility = View.GONE
        } catch (_: Exception) { image.visibility = View.GONE; fallback.visibility = View.VISIBLE }
    }
}
