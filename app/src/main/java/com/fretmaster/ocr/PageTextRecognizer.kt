package com.fretmaster.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Reads the text off a single rendered page image. */
interface PageTextRecognizer : Closeable {
    suspend fun recognize(bitmap: Bitmap): String

    override fun close() = Unit
}

/**
 * On-device OCR backed by ML Kit's bundled Latin text recognizer. The model
 * ships inside the APK, so recognition works completely offline.
 */
class MlKitPageRecognizer : PageTextRecognizer {
    private val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun recognize(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        client.process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.text)
            }
            .addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
    }

    override fun close() {
        client.close()
    }
}
