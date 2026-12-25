package com.echocycle.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.SoundClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

object MediaStoreToneImporter {

    private const val APP_SUBFOLDER = "EchoCycle"
    private const val WAVEFORM_BARS = 24

    suspend fun importAudioUri(
        context: Context,
        sourceUri: Uri,
        packId: String,
        channelType: ChannelType
    ): Result<SoundClip> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val resolvedName = queryDisplayName(context, sourceUri) ?: "audio_${System.currentTimeMillis()}.mp3"
            val mimeType = resolver.getType(sourceUri)
                ?: guessMimeType(resolvedName)
                ?: "audio/mpeg"

            resolver.openInputStream(sourceUri)?.use { stream ->
                importFromInputStreamInternal(
                    context = context,
                    inputStream = stream,
                    rawFileName = resolvedName,
                    mimeType = mimeType,
                    packId = packId,
                    channelType = channelType
                )
            } ?: error("No se pudo abrir el archivo de audio seleccionado.")
        }
    }

    suspend fun importFromInputStream(
        context: Context,
        inputStream: InputStream,
        fileName: String,
        mimeType: String,
        packId: String,
        channelType: ChannelType
    ): Result<SoundClip> = withContext(Dispatchers.IO) {
        runCatching {
            importFromInputStreamInternal(
                context = context,
                inputStream = inputStream,
                rawFileName = fileName,
                mimeType = mimeType,
                packId = packId,
                channelType = channelType
            )
        }
    }

    fun deleteMediaStoreUri(context: Context, uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        }
    }

    private suspend fun importFromInputStreamInternal(
        context: Context,
        inputStream: InputStream,
        rawFileName: String,
        mimeType: String,
        packId: String,
        channelType: ChannelType
    ): SoundClip {
        val safeBase = sanitizeFileName(rawFileName)
        val extension = safeBase.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            .ifBlank { extensionFromMime(mimeType) }
        val cleanTitle = cleanDisplayTitle(safeBase)
        val uniqueStorageName = "${packId.take(8)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.$extension"
        val normalizedMime = if (mimeType.startsWith("audio/")) mimeType else guessMimeType(uniqueStorageName) ?: "audio/mpeg"

        // Buffer up to 4 MB for fast waveform sampling & copy; larger files stream directly via temp file.
        val tempFile = File(context.cacheDir, "import_$uniqueStorageName")
        try {
            tempFile.outputStream().use { out ->
                inputStream.copyTo(out)
            }
            if (tempFile.length() == 0L) {
                error("El archivo de audio está vacío.")
            }

            val durationMs = readDurationMs(tempFile)
            val waveform = computeWaveformBars(tempFile, cleanTitle)
            val targetUri = writeToMediaStore(
                context = context,
                sourceFile = tempFile,
                storageName = uniqueStorageName,
                displayTitle = cleanTitle,
                mimeType = normalizedMime,
                channelType = channelType
            )

            return SoundClip(
                id = UUID.randomUUID().toString(),
                displayName = cleanTitle,
                mediaStoreUri = targetUri.toString(),
                durationMs = durationMs,
                mimeType = normalizedMime,
                waveformBars = waveform
            )
        } finally {
            tempFile.delete()
        }
    }

    private suspend fun writeToMediaStore(
        context: Context,
        sourceFile: File,
        storageName: String,
        displayTitle: String,
        mimeType: String,
        channelType: ChannelType
    ): Uri {
        val isNotification = channelType == ChannelType.NOTIFICATION
        val dirName = if (isNotification) Environment.DIRECTORY_NOTIFICATIONS else Environment.DIRECTORY_RINGTONES

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, storageName)
                put(MediaStore.MediaColumns.TITLE, displayTitle)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$dirName/$APP_SUBFOLDER")
                put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                put(MediaStore.Audio.Media.IS_RINGTONE, if (isNotification) 0 else 1)
                put(MediaStore.Audio.Media.IS_ALARM, 0)
                put(MediaStore.Audio.Media.IS_MUSIC, 0)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val itemUri = resolver.insert(collection, values)
                ?: error("Android rechazó registrar el tono en MediaStore.")

            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("No se pudo escribir en MediaStore.")

                val publish = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(itemUri, publish, null, null)
                return itemUri
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val baseDir = context.getExternalFilesDir(dirName) ?: File(context.filesDir, dirName)
            val appDir = File(baseDir, APP_SUBFOLDER).apply { mkdirs() }
            val dest = File(appDir, storageName)
            sourceFile.copyTo(dest, overwrite = true)

            val scannedUri = scanFileAndGetUri(context, dest.absolutePath, mimeType)
            return scannedUri ?: Uri.fromFile(dest)
        }
    }

    private suspend fun scanFileAndGetUri(
        context: Context,
        path: String,
        mimeType: String
    ): Uri? = suspendCancellableCoroutine { cont ->
        MediaScannerConnection.scanFile(
            context,
            arrayOf(path),
            arrayOf(mimeType)
        ) { _, uri ->
            if (cont.isActive) cont.resume(uri)
        }
    }

    private fun readDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Builds a smooth 24-bar visual envelope from sampled file bytes so every clip has
     * a unique, organic waveform without pulling heavy native decoding libraries.
     */
    private fun computeWaveformBars(file: File, seedTitle: String): List<Float> {
        val sample = runCatching {
            val length = file.length()
            if (length <= 64L) return@runCatching ByteArray(0)
            val chunkSize = 48 * 1024
            val baos = ByteArrayOutputStream()
            file.inputStream().use { inp ->
                val buf = ByteArray(4096)
                var total = 0
                while (total < chunkSize) {
                    val read = inp.read(buf, 0, minOf(buf.size, chunkSize - total))
                    if (read <= 0) break
                    baos.write(buf, 0, read)
                    total += read
                }
            }
            baos.toByteArray()
        }.getOrDefault(ByteArray(0))

        if (sample.size < WAVEFORM_BARS * 4) {
            val hash = seedTitle.hashCode()
            return List(WAVEFORM_BARS) { i ->
                val wave = abs(sin((i + (hash and 0xF)) * 0.62)).toFloat()
                (0.22f + wave * 0.72f).coerceIn(0.18f, 0.98f)
            }
        }

        val bucketSize = max(1, sample.size / WAVEFORM_BARS)
        val raw = FloatArray(WAVEFORM_BARS) { i ->
            val start = i * bucketSize
            val end = minOf(sample.size, start + bucketSize)
            var sum = 0f
            for (idx in start until end) {
                sum += abs(sample[idx].toInt())
            }
            sum / max(1, end - start)
        }
        val minVal = raw.minOrNull() ?: 0f
        val maxVal = raw.maxOrNull() ?: 1f
        val span = (maxVal - minVal).takeIf { it > 0.01f } ?: 1f

        return raw.mapIndexed { idx, value ->
            val normalized = (value - minVal) / span
            val envelope = 0.65f + 0.35f * sin(Math.PI * (idx + 0.5) / WAVEFORM_BARS).toFloat()
            (0.18f + normalized * 0.78f * envelope).coerceIn(0.18f, 1.0f)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else null
            }
        }.getOrNull()
    }

    fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "")
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "_")
            .trim()
        return base.ifBlank { "sound.mp3" }
    }

    fun cleanDisplayTitle(fileName: String): String {
        val withoutExt = fileName.substringBeforeLast('.')
        return withoutExt
            .replace(Regex("[_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Audio" }
    }

    fun guessMimeType(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp3" -> "audio/mpeg"
            "ogg", "oga" -> "audio/ogg"
            "wav" -> "audio/wav"
            "m4a", "mp4" -> "audio/mp4"
            "flac" -> "audio/flac"
            "opus" -> "audio/opus"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        }
    }

    private fun extensionFromMime(mime: String): String = when {
        mime.contains("ogg") -> "ogg"
        mime.contains("wav") -> "wav"
        mime.contains("mp4") || mime.contains("m4a") -> "m4a"
        mime.contains("flac") -> "flac"
        mime.contains("opus") -> "opus"
        else -> "mp3"
    }
}
