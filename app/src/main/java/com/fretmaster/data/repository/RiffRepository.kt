package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.audio.WavCodec
import com.fretmaster.music.RiffAnalysis
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RiffTake(
    val file: File,
    val durationMs: Long,
    val recordedAt: Long,
    val analysis: RiffAnalysis? = null,
) {
    val id: String get() = file.name

    val displayName: String = SimpleDateFormat("d MMM · HH:mm", Locale.getDefault())
        .format(Date(recordedAt))
}

/**
 * Stores takes as plain WAV files in app-private storage, so no storage
 * permission is needed and nothing leaks into the user's music library.
 */
class RiffRepository(context: Context) {

    private val directory = File(context.applicationContext.filesDir, "riffs").apply { mkdirs() }
    private val analysisStore = RiffAnalysisStore(context)

    fun newTakeFile(): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        var file = File(directory, "riff_$stamp.wav")
        var suffix = 2
        while (file.exists()) {
            file = File(directory, "riff_${stamp}_$suffix.wav")
            suffix++
        }
        return file
    }

    fun list(): List<RiffTake> {
        val files = directory.listFiles { file -> file.isFile && file.extension.equals("wav", true) }
            ?: return emptyList()
        return files
            .map { file ->
                RiffTake(
                    file = file,
                    durationMs = WavCodec.durationMsOf(file),
                    recordedAt = file.lastModified(),
                    analysis = analysisStore.get(file),
                )
            }
            .sortedByDescending { it.recordedAt }
    }

    fun analysisOf(file: File): RiffAnalysis? = analysisStore.get(file)

    fun saveAnalysis(file: File, analysis: RiffAnalysis) = analysisStore.put(file, analysis)

    fun delete(take: RiffTake): Boolean {
        analysisStore.remove(take.file)
        return take.file.delete()
    }

    fun deleteFile(file: File): Boolean {
        analysisStore.remove(file)
        return file.delete()
    }

    fun totalBytes(): Long =
        directory.listFiles()?.sumOf { it.length() } ?: 0L
}
