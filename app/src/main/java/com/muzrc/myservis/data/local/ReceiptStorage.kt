package com.muzrc.myservis.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ReceiptStorage {
    private const val MAX_DIM = 1280

    suspend fun saveCompressedReceipt(context: Context, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Gagal membuka gambar resit.")
                val original = input.use { BitmapFactory.decodeStream(it) }
                    ?: error("Format gambar tidak disokong.")

                val scaled = scaleBitmap(original, MAX_DIM)
                if (scaled !== original) original.recycle()

                val dir = File(context.filesDir, "receipts").apply { mkdirs() }
                val outFile = File(dir, "resit_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                }
                scaled.recycle()
                outFile
            }
        }

    suspend fun readCompressedBytes(context: Context, sourceUri: Uri): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Gagal membuka gambar.")
                val original = input.use { BitmapFactory.decodeStream(it) }
                    ?: error("Gambar tidak sah.")
                val scaled = scaleBitmap(original, MAX_DIM)
                if (scaled !== original) original.recycle()

                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                scaled.recycle()
                baos.toByteArray()
            }
        }

    fun deleteReceiptFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
