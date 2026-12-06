package com.example.mymedicinecabinet.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

object MedicinePhotoStore {
    fun cameraTarget(context: Context): Pair<File, Uri> {
        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(directory, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun copyToPrivateStorage(context: Context, source: Uri): String {
        val directory = File(context.filesDir, "medicine_photos").apply { mkdirs() }
        val file = File(directory, "${UUID.randomUUID()}.jpg")
        try {
            context.contentResolver.openInputStream(source).use { input ->
                requireNotNull(input) { "Не удалось открыть фотографию" }
                file.outputStream().use { output -> input.copyTo(output) }
            }
            return file.absolutePath
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }
}
