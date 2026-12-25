package com.echocycle.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.PackEmblem
import com.echocycle.app.model.SoundClip
import com.echocycle.app.model.SoundPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class PackArchiveClipEntry(
    val archivePath: String,
    val displayName: String,
    val mimeType: String = "audio/mpeg",
    val order: Int = 0
)

@Serializable
data class PackArchiveManifest(
    val version: Int = 1,
    val name: String,
    val subtitle: String = "",
    val emblem: String = PackEmblem.NEEDLE.id,
    val seedColorHex: Long = 0xFFFF3B5CL,
    val channelType: String = ChannelType.NOTIFICATION.name,
    val clips: List<PackArchiveClipEntry> = emptyList()
)

object PackArchiveManager {
    const val MANIFEST_FILE = "pack.json"
    private val SUPPORTED_AUDIO_EXTENSIONS = setOf("mp3", "ogg", "oga", "wav", "m4a", "flac", "opus")

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun exportPackToZip(
        context: Context,
        pack: SoundPack
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val slug = sanitizeSlug(pack.name)
            val outFile = File(exportDir, "$slug.ecpack.zip")

            val manifestClips = mutableListOf<PackArchiveClipEntry>()

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
                pack.clips.forEachIndexed { index, clip ->
                    val ext = extensionForMime(clip.mimeType)
                    val safeName = MediaStoreToneImporter.sanitizeFileName("${clip.displayName}.$ext")
                    val archivePath = "audio/${index.toString().padStart(2, '0')}_$safeName"

                    val uri = Uri.parse(clip.mediaStoreUri)
                    val copied = context.contentResolver.openInputStream(uri)?.use { inp ->
                        zip.putNextEntry(ZipEntry(archivePath))
                        inp.copyTo(zip)
                        zip.closeEntry()
                        true
                    } ?: false

                    if (copied) {
                        manifestClips.add(
                            PackArchiveClipEntry(
                                archivePath = archivePath,
                                displayName = clip.displayName,
                                mimeType = clip.mimeType,
                                order = index
                            )
                        )
                    }
                }

                val manifest = PackArchiveManifest(
                    version = 1,
                    name = pack.name,
                    subtitle = pack.subtitle,
                    emblem = pack.emblem.id,
                    seedColorHex = pack.seedColorHex,
                    channelType = pack.channelType.name,
                    clips = manifestClips
                )
                val manifestBytes = json.encodeToString(PackArchiveManifest.serializer(), manifest).toByteArray(Charsets.UTF_8)
                zip.putNextEntry(ZipEntry(MANIFEST_FILE))
                zip.write(manifestBytes)
                zip.closeEntry()
            }

            outFile
        }
    }

    /**
     * Imports either an EchoCycle `.ecpack.zip` (with `pack.json`) or a plain `.zip`
     * containing `.mp3/.ogg/.wav/.m4a/.flac/.opus` files.
     */
    suspend fun importPackFromZip(
        context: Context,
        zipUri: Uri,
        fallbackChannelType: ChannelType
    ): Result<SoundPack> = withContext(Dispatchers.IO) {
        runCatching {
            val extractDir = File(context.cacheDir, "zip_import_${UUID.randomUUID().toString().take(8)}").apply { mkdirs() }
            try {
                var manifest: PackArchiveManifest? = null
                val extractedFiles = linkedMapOf<String, File>()

                context.contentResolver.openInputStream(zipUri)?.use { raw ->
                    ZipInputStream(BufferedInputStream(raw)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && isSafeZipPath(entry.name)) {
                                val normalizedName = entry.name.replace('\\', '/')
                                if (normalizedName == MANIFEST_FILE) {
                                    val text = zis.readBytes().toString(Charsets.UTF_8)
                                    manifest = runCatching {
                                        json.decodeFromString(PackArchiveManifest.serializer(), text)
                                    }.getOrNull()
                                } else {
                                    val ext = normalizedName.substringAfterLast('.', "").lowercase()
                                    if (ext in SUPPORTED_AUDIO_EXTENSIONS) {
                                        val flatName = "${extractedFiles.size}_${MediaStoreToneImporter.sanitizeFileName(normalizedName)}"
                                        val target = File(extractDir, flatName)
                                        FileOutputStream(target).use { out -> zis.copyTo(out) }
                                        extractedFiles[normalizedName] = target
                                    }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                } ?: error("No se pudo leer el archivo .zip.")

                if (extractedFiles.isEmpty()) {
                    error("El .zip no contiene archivos de audio compatibles (.mp3, .ogg, .wav, .m4a, .flac).")
                }

                val packId = UUID.randomUUID().toString()
                val channel = manifest?.channelType?.let {
                    runCatching { ChannelType.valueOf(it) }.getOrNull()
                } ?: fallbackChannelType

                val importedClips = mutableListOf<SoundClip>()
                val currentManifest = manifest
                if (currentManifest != null && currentManifest.clips.isNotEmpty()) {
                    currentManifest.clips.sortedBy { it.order }.forEach { clipEntry ->
                        val file = extractedFiles[clipEntry.archivePath.replace('\\', '/')]
                            ?: return@forEach
                        val mime = clipEntry.mimeType.ifBlank {
                            MediaStoreToneImporter.guessMimeType(file.name) ?: "audio/mpeg"
                        }
                        file.inputStream().use { inp ->
                            MediaStoreToneImporter.importFromInputStream(
                                context = context,
                                inputStream = inp,
                                fileName = "${clipEntry.displayName}.${file.extension.ifBlank { "mp3" }}",
                                mimeType = mime,
                                packId = packId,
                                channelType = channel
                            ).getOrNull()?.let { importedClips.add(it.copy(displayName = clipEntry.displayName)) }
                        }
                    }
                } else {
                    extractedFiles.entries.sortedBy { it.key.lowercase() }.forEach { (origPath, file) ->
                        val mime = MediaStoreToneImporter.guessMimeType(origPath) ?: "audio/mpeg"
                        val cleanName = MediaStoreToneImporter.sanitizeFileName(origPath)
                        file.inputStream().use { inp ->
                            MediaStoreToneImporter.importFromInputStream(
                                context = context,
                                inputStream = inp,
                                fileName = cleanName,
                                mimeType = mime,
                                packId = packId,
                                channelType = channel
                            ).getOrNull()?.let { importedClips.add(it) }
                        }
                    }
                }

                if (importedClips.isEmpty()) {
                    error("No se pudieron importar los audios del paquete.")
                }

                val zipDisplayName = queryZipName(context, zipUri)
                    ?.removeSuffix(".ecpack.zip")
                    ?.removeSuffix(".zip")
                    ?.replace('_', ' ')
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Pack importado"

                SoundPack(
                    id = packId,
                    name = currentManifest?.name ?: zipDisplayName,
                    subtitle = currentManifest?.subtitle ?: "${importedClips.size} audios importados",
                    emblem = currentManifest?.emblem?.let { PackEmblem.fromId(it) } ?: PackEmblem.DISC,
                    seedColorHex = currentManifest?.seedColorHex ?: 0xFF38BDF8L,
                    channelType = channel,
                    clips = importedClips,
                    currentIndex = 0
                )
            } finally {
                extractDir.deleteRecursively()
            }
        }
    }

    fun isSafeZipPath(entryName: String): Boolean {
        val normalized = entryName.replace('\\', '/')
        if (normalized.isBlank()) return false
        if (normalized.startsWith("/")) return false
        if (normalized.contains("../") || normalized.endsWith("..") || normalized == "..") return false
        return true
    }

    fun sanitizeSlug(name: String): String {
        return name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "echocycle_pack" }
    }

    fun encodeManifest(manifest: PackArchiveManifest): String =
        json.encodeToString(PackArchiveManifest.serializer(), manifest)

    fun decodeManifest(raw: String): PackArchiveManifest =
        json.decodeFromString(PackArchiveManifest.serializer(), raw)

    private fun extensionForMime(mime: String): String = when {
        mime.contains("ogg") -> "ogg"
        mime.contains("wav") -> "wav"
        mime.contains("mp4") || mime.contains("m4a") -> "m4a"
        mime.contains("flac") -> "flac"
        mime.contains("opus") -> "opus"
        else -> "mp3"
    }

    private fun queryZipName(context: Context, uri: Uri): String? {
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
}
