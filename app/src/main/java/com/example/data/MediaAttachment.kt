package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class MediaKind(val key: String, val label: String) {
    AUDIO("audio", "Audio"),
    VIDEO("video", "Video"),
    IMAGE("image", "Picture"),
    DOCUMENT("document", "File");

    companion object {
        fun fromKey(raw: String?): MediaKind =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: DOCUMENT

        fun fromMime(mimeType: String?, fileName: String? = null): MediaKind {
            val mime = mimeType.orEmpty().lowercase(Locale.ROOT)
            val ext = fileName.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                mime.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "flac", "ogg", "opus") -> AUDIO
                mime.startsWith("video/") || ext in setOf("mp4", "mov", "mkv", "webm", "3gp", "avi") -> VIDEO
                mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic") -> IMAGE
                else -> DOCUMENT
            }
        }
    }
}

object MediaAttachmentBounds {
    const val MAX_ATTACHMENTS = 6
    const val MAX_LOCAL_FILE_BYTES = 50L * 1024L * 1024L // 50 MB max per file in private vault
    const val MAX_COVER_THUMB_B64_CHARS = 65_000 // ~48 KB JPEG thumbnail (safe inside Firestore doc)
    const val MAX_FILE_NAME = 120
    const val MAX_MIME = 80
    const val MAX_LOCAL_PATH = 200
    const val BUCKET_ROYALTIES = "royalties"
    const val BUCKET_MARKETPLACE = "marketplace"
}

@Keep
@IgnoreExtraProperties
data class MediaAttachment(
    val id: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val kind: String = MediaKind.IMAGE.key,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val localPath: String = "", // Relative path inside context.filesDir/uploads/
    val remoteUrl: String = "",
) {
    val parsedKind: MediaKind get() = MediaKind.fromKey(kind)

    val formattedSize: String
        get() = when {
            sizeBytes >= 1024L * 1024L -> "%.1f MB".format(Locale.US, sizeBytes / (1024.0 * 1024.0))
            sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
            sizeBytes > 0L -> "$sizeBytes B"
            else -> "File"
        }

    val formattedDuration: String
        get() {
            if (durationMs <= 0L) return ""
            val totalSeconds = durationMs / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%d:%02d".format(Locale.US, minutes, seconds)
        }

    fun toFirestoreMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "id" to id.take(64).ifBlank { UUID.randomUUID().toString().replace("-", "").take(16) },
            "fileName" to fileName.trim().take(MediaAttachmentBounds.MAX_FILE_NAME).ifBlank { "attachment" },
            "mimeType" to mimeType.trim().take(MediaAttachmentBounds.MAX_MIME).ifBlank { "application/octet-stream" },
            "kind" to parsedKind.key,
            "sizeBytes" to sizeBytes.coerceIn(0L, MediaAttachmentBounds.MAX_LOCAL_FILE_BYTES),
        )
        if (durationMs in 1L..86_400_000L) map["durationMs"] = durationMs
        val cleanPath = localPath.trim().take(MediaAttachmentBounds.MAX_LOCAL_PATH)
        if (cleanPath.isNotEmpty() && !cleanPath.contains("..")) map["localPath"] = cleanPath
        val cleanRemote = remoteUrl.trim().take(500)
        if (cleanRemote.startsWith("https://", true) || cleanRemote.startsWith("http://", true)) {
            map["remoteUrl"] = cleanRemote
        }
        return map
    }
}

/**
 * Private on-device media vault using Android zero-permission system pickers.
 * Stores picked audio, video, image, and product/service files inside app-private storage
 * (`filesDir/uploads/`) so they remain accessible offline and after restarts.
 */
object LocalMediaVault {

    private fun uploadsRoot(context: Context): File =
        File(context.filesDir, "uploads").apply { mkdirs() }

    fun resolveLocalFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val root = uploadsRoot(context).canonicalFile
        val target = File(root, relativePath).canonicalFile
        if (!target.path.startsWith(root.path)) return null
        return target
    }

    fun exists(context: Context, relativePath: String): Boolean =
        resolveLocalFile(context, relativePath)?.exists() == true

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        bucket: String,
        fallbackKind: MediaKind,
    ): Result<MediaAttachment> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = ""
            var reportedSize = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) displayName = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                }
            }

            if (reportedSize > MediaAttachmentBounds.MAX_LOCAL_FILE_BYTES) {
                return@withContext Result.failure(IllegalArgumentException("File exceeds 50 MB limit. Choose a smaller file."))
            }

            val detectedMime = resolver.getType(uri)
                ?.takeIf { it.isNotBlank() }
                ?: run {
                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                }
                ?: when (fallbackKind) {
                    MediaKind.AUDIO -> "audio/mpeg"
                    MediaKind.VIDEO -> "video/mp4"
                    MediaKind.IMAGE -> "image/jpeg"
                    MediaKind.DOCUMENT -> "application/octet-stream"
                }

            val kind = MediaKind.fromMime(detectedMime, displayName).let {
                if (it == MediaKind.DOCUMENT && fallbackKind != MediaKind.DOCUMENT) fallbackKind else it
            }

            val extension = displayName.substringAfterLast('.', "")
                .takeIf { it.length in 1..6 && it.all(Char::isLetterOrDigit) }
                ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(detectedMime)
                ?: when (kind) {
                    MediaKind.AUDIO -> "mp3"
                    MediaKind.VIDEO -> "mp4"
                    MediaKind.IMAGE -> "jpg"
                    MediaKind.DOCUMENT -> "bin"
                }

            val safeName = displayName.trim()
                .ifBlank { "${kind.label.lowercase(Locale.ROOT)}_${System.currentTimeMillis() % 10000}.$extension" }
                .take(MediaAttachmentBounds.MAX_FILE_NAME)

            val safeBucket = bucket.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "media" }
            val id = UUID.randomUUID().toString().replace("-", "").take(16)
            val relativePath = "$safeBucket/$id.$extension"
            val destFile = resolveLocalFile(context, relativePath)
                ?: return@withContext Result.failure(IllegalStateException("Could not prepare storage path."))
            destFile.parentFile?.mkdirs()

            var copiedBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        copiedBytes += read
                        if (copiedBytes > MediaAttachmentBounds.MAX_LOCAL_FILE_BYTES) {
                            destFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("File exceeds 50 MB limit. Choose a smaller file.")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not read selected file."))

            var durationMs = 0L
            if (kind == MediaKind.AUDIO || kind == MediaKind.VIDEO) {
                durationMs = extractDurationMs(destFile)
            }

            Result.success(
                MediaAttachment(
                    id = id,
                    fileName = safeName,
                    mimeType = detectedMime.take(MediaAttachmentBounds.MAX_MIME),
                    kind = kind.key,
                    sizeBytes = copiedBytes,
                    durationMs = durationMs,
                    localPath = relativePath,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceIn(0L, 86_400_000L) ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun buildCoverThumbnailBase64(context: Context, attachment: MediaAttachment): String =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = when (attachment.parsedKind) {
                    MediaKind.IMAGE -> decodeLocalImageBitmap(context, attachment.localPath, maxPx = 420)
                    MediaKind.VIDEO -> buildVideoThumbnailBitmap(context, attachment.localPath)
                    else -> null
                } ?: return@withContext ""

                val scaled = scaleBitmapDown(bitmap, 420)
                val out = ByteArrayOutputStream()
                for (quality in listOf(72, 56, 42, 30)) {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= MediaAttachmentBounds.MAX_COVER_THUMB_B64_CHARS) {
                        return@withContext encoded
                    }
                }
                ""
            } catch (_: Exception) {
                ""
            }
        }

    fun decodeThumbnailBase64(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeLocalImageBitmap(context: Context, relativePath: String, maxPx: Int = 960): Bitmap? {
        val file = resolveLocalFile(context, relativePath) ?: return null
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxDim / sample > maxPx * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.let { scaleBitmapDown(it, maxPx) }
        } catch (_: Exception) {
            null
        }
    }

    fun buildVideoThumbnailBitmap(context: Context, relativePath: String): Bitmap? {
        val file = resolveLocalFile(context, relativePath) ?: return null
        if (!file.exists()) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?.let { scaleBitmapDown(it, 640) }
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun deleteLocalFile(context: Context, relativePath: String) {
        try {
            val file = resolveLocalFile(context, relativePath) ?: return
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    private fun scaleBitmapDown(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = maxOf(w, h)
        if (longest <= maxDim || longest <= 0) return source
        val ratio = maxDim.toFloat() / longest.toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }
}
