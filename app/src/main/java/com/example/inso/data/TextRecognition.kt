package com.example.inso.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException

class TextRecognition {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun loadScaledBitmap(path: String): Bitmap = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)

        var scale = 1
        while (bounds.outWidth / scale / 2 >= MAX_DIMENSION &&
            bounds.outHeight / scale / 2 >= MAX_DIMENSION) {
            scale *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = scale }
        BitmapFactory.decodeFile(path, options) ?: throw IOException("Could not decode $path")
    }

    suspend fun recognize(bitmap: Bitmap): String =
        recognizer.process(InputImage.fromBitmap(bitmap, 0)).await().text

    private companion object { const val MAX_DIMENSION = 1080 }
}