package com.fretmaster.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.fretmaster.music.cleanOcrChart
import com.fretmaster.music.joinImportedPages
import java.io.File
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Progress tick while one file / page is being read. All indexes are 1-based. */
data class ChartImportProgress(
    val fileName: String,
    val fileIndex: Int,
    val fileCount: Int,
    val pageIndex: Int,
    val pageCount: Int,
) {
    val label: String
        get() = when {
            pageCount > 1 -> "Reading $fileName · page $pageIndex of $pageCount"
            fileCount > 1 -> "Reading file $fileIndex of $fileCount · $fileName"
            else -> "Reading $fileName"
        }
}

data class ChartImportResult(
    /** Cleaned chart text joined from every readable page. */
    val text: String,
    /** Number of pages that produced usable text. */
    val pages: Int,
    /** Number of files that produced usable text. */
    val files: Int,
    /** Friendly per-file problems (unreadable, password-protected, no text, …). */
    val problems: List<String>,
)

/**
 * Imports chord charts from picked images and PDFs entirely on-device.
 *
 * Images are decoded (downsampled when very large) and PDFs are rasterised page
 * by page with the platform [PdfRenderer], then each page goes through
 * [PageTextRecognizer] and [cleanOcrChart]. A bad file never aborts the import;
 * it is reported in [ChartImportResult.problems] and the rest still load.
 */
class ChartImportEngine(private val context: Context) {

    suspend fun import(
        uris: List<Uri>,
        onProgress: (ChartImportProgress) -> Unit = {},
    ): ChartImportResult = withContext(Dispatchers.IO) {
        val recognizer = MlKitPageRecognizer()
        val pages = ArrayList<String>()
        val problems = ArrayList<String>()
        var contributingFiles = 0
        try {
            uris.forEachIndexed { index, uri ->
                coroutineContext.ensureActive()
                val name = displayName(uri) ?: "file ${index + 1}"
                try {
                    when (fileKind(uri, name)) {
                        FileKind.IMAGE -> {
                            onProgress(ChartImportProgress(name, index + 1, uris.size, 1, 1))
                            val bitmap = decodeDownsampled(uri)
                            if (bitmap == null) {
                                problems += "Couldn't open image $name"
                            } else {
                                val raw = try {
                                    recognizer.recognize(bitmap)
                                } finally {
                                    bitmap.recycle()
                                }
                                val cleaned = cleanOcrChart(raw)
                                if (cleaned.isBlank()) {
                                    problems += "No text found in $name"
                                } else {
                                    pages += cleaned
                                    contributingFiles++
                                }
                            }
                        }

                        FileKind.PDF -> {
                            if (importPdf(uri, name, index, uris.size, recognizer, onProgress, pages, problems)) {
                                contributingFiles++
                            }
                        }

                        FileKind.UNSUPPORTED -> problems += "Skipped $name — not an image or PDF"
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: SecurityException) {
                    problems += "$name is password-protected or can't be opened"
                } catch (_: Exception) {
                    problems += "Couldn't read $name"
                }
            }
        } finally {
            recognizer.close()
        }
        ChartImportResult(
            text = joinImportedPages(pages),
            pages = pages.size,
            files = contributingFiles,
            problems = problems,
        )
    }

    private suspend fun importPdf(
        uri: Uri,
        name: String,
        fileIndex: Int,
        fileCount: Int,
        recognizer: PageTextRecognizer,
        onProgress: (ChartImportProgress) -> Unit,
        pages: MutableList<String>,
        problems: MutableList<String>,
    ): Boolean {
        // PdfRenderer needs a seekable descriptor, which some document providers
        // can't hand out, so copy the document into a short-lived cache file.
        val temp = File.createTempFile("chart_import_", ".pdf", context.cacheDir)
        try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied) {
                problems += "Couldn't open $name"
                return false
            }

            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                val renderer = PdfRenderer(descriptor)
                try {
                    val pageCount = renderer.pageCount
                    if (pageCount == 0) {
                        problems += "No pages in $name"
                        return false
                    }
                    var addedPages = 0
                    for (page in 0 until pageCount) {
                        coroutineContext.ensureActive()
                        onProgress(ChartImportProgress(name, fileIndex + 1, fileCount, page + 1, pageCount))
                        val bitmap = renderPdfPage(renderer, page)
                        val raw = try {
                            recognizer.recognize(bitmap)
                        } finally {
                            bitmap.recycle()
                        }
                        val cleaned = cleanOcrChart(raw)
                        if (cleaned.isNotBlank()) {
                            pages += cleaned
                            addedPages++
                        }
                    }
                    if (addedPages == 0) {
                        problems += "No text found in $name"
                        return false
                    }
                    return true
                } finally {
                    renderer.close()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } finally {
            temp.delete()
        }
    }

    private fun renderPdfPage(renderer: PdfRenderer, index: Int): Bitmap {
        val page = renderer.openPage(index)
        try {
            val width = PDF_RENDER_WIDTH
            val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bitmap
        } finally {
            page.close()
        }
    }

    private fun decodeDownsampled(uri: Uri, maxDimension: Int = MAX_IMAGE_DIMENSION): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private fun fileKind(uri: Uri, name: String): FileKind {
        val mime = try {
            context.contentResolver.getType(uri)?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        }
        val extension = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            mime?.startsWith("image/") == true || extension in IMAGE_EXTENSIONS -> FileKind.IMAGE
            mime == "application/pdf" || extension == "pdf" -> FileKind.PDF
            else -> FileKind.UNSUPPORTED
        }
    }

    private fun displayName(uri: Uri): String? {
        val queried = try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    private enum class FileKind { IMAGE, PDF, UNSUPPORTED }

    private companion object {
        const val PDF_RENDER_WIDTH = 1600
        const val MAX_IMAGE_DIMENSION = 2600
        val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "bmp", "gif", "heic", "heif")
    }
}
