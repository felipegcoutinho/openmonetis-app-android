package com.openmonetis.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.openmonetis.core.model.PendingLocalAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Prepares user-picked or shared files for OpenMonetis attachment upload:
 * - Preserves whitelisted PDF/JPEG/PNG/WebP files directly in private app cache.
 * - Converts non-whitelisted images (e.g. HEIC/HEIF/BMP) to JPEG before `prepare`.
 * - Cleans up temporary files after confirmed upload or cancellation.
 */
class AttachmentMediaPreparer(context: Context) {

    private val appContext = context.applicationContext
    private val attachmentsDir: File
        get() = File(appContext.cacheDir, "pending_attachments").apply { mkdirs() }

    suspend fun prepareFromUri(uri: Uri): Result<PendingLocalAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val rawMime = resolver.getType(uri)?.lowercase().orEmpty()
            val originalName = queryDisplayName(uri) ?: "comprovante"

            val allowedDirectly = rawMime in DIRECT_ALLOWED_MIME_TYPES
            if (allowedDirectly) {
                val ext = extensionForMime(rawMime)
                val finalName = ensureExtension(originalName, ext)
                val targetFile = File(attachmentsDir, "${UUID.randomUUID()}.$ext")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Não foi possível ler o arquivo selecionado.")

                val size = targetFile.length()
                require(size in 1..MAX_ATTACHMENT_BYTES) {
                    "O arquivo excede o limite máximo de 50 MB."
                }
                PendingLocalAttachment(
                    localPath = targetFile.absolutePath,
                    fileName = finalName,
                    mimeType = rawMime,
                    fileSize = size,
                )
            } else if (rawMime.startsWith("image/") || rawMime.isEmpty()) {
                val bitmap = decodeBitmap(uri)
                    ?: error("Formato de arquivo não suportado. Use PDF, JPEG, PNG ou WebP.")
                val scaled = scaleDownIfNeeded(bitmap, MAX_IMAGE_DIMENSION)
                val targetFile = File(attachmentsDir, "${UUID.randomUUID()}.jpg")
                FileOutputStream(targetFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()

                val baseName = originalName.substringBeforeLast('.').ifBlank { "comprovante" }
                PendingLocalAttachment(
                    localPath = targetFile.absolutePath,
                    fileName = "$baseName.jpg",
                    mimeType = "image/jpeg",
                    fileSize = targetFile.length(),
                )
            } else {
                error("Formato não suportado. Envie imagem ou PDF.")
            }
        }
    }

    fun createCameraCaptureFile(): File = File(attachmentsDir, "camera_${UUID.randomUUID()}.jpg")

    fun deleteFile(localPath: String) {
        runCatching { File(localPath).delete() }
    }

    fun clearAllTempFiles() {
        runCatching {
            attachmentsDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun decodeBitmap(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        }
    }.getOrNull()

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = maxOf(width, height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun extensionForMime(mimeType: String): String = when (mimeType) {
        "application/pdf" -> "pdf"
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> "jpg"
    }

    private fun ensureExtension(name: String, ext: String): String {
        val clean = name.trim().ifBlank { "comprovante" }
        return if (clean.contains('.')) clean else "$clean.$ext"
    }

    private companion object {
        val DIRECT_ALLOWED_MIME_TYPES = setOf(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "image/webp",
        )
        const val MAX_ATTACHMENT_BYTES = 50L * 1024L * 1024L
        const val MAX_IMAGE_DIMENSION = 2048
    }
}
