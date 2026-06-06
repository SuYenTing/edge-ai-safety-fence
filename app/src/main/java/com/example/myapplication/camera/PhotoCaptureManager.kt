package com.example.myapplication.camera

import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import com.example.myapplication.model.MonitorMode
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoCaptureManager(private val context: Context) {
    fun saveBitmap(bitmap: Bitmap, mode: MonitorMode): String {
        val directory = File(
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
            "intrusion_events"
        )
        directory.mkdirs()

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(directory, "intrusion_${mode.name.lowercase(Locale.US)}_$stamp.jpg")

        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
        }

        return file.absolutePath
    }
}
