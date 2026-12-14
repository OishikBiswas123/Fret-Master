package com.fretmaster.data.repository

import android.content.Context
import com.fretmaster.audio.WavCodec
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RiffTake(
    val file: File,
    val durationMs: Long,
    val recordedAt: Long,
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
                )
            }
            .sortedByDescending { it.recordedAt }
    }

    fun delete(take: RiffTake): Boolean = take.file.delete()

    fun deleteFile(file: File): Boolean = file.delete()

    fun totalBytes(): Long =
        directory.listFiles()?.sumOf { it.length() } ?: 0L
}
