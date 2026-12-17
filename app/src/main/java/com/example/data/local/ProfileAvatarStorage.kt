package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min

object ProfileAvatarStorage {

    private const val AVATAR_DIR = "avatars"
    private const val MAX_AVATAR_PX = 512
    private const val MAX_SOURCE_BYTES = 15L * 1024L * 1024L
    private const val MAX_SOURCE_DIMENSION = 10_000

    fun isPathInsideDirectory(baseDir: File, targetFile: File): Boolean {
        return runCatching {
            val baseCanonical = baseDir.canonicalFile
            val targetCanonical = targetFile.canonicalFile
            val basePrefix = baseCanonical.path.let { path ->
                if (path.endsWith(File.separator)) path else "$path${File.separator}"
            }
            targetCanonical.path.startsWith(basePrefix)
        }.getOrDefault(false)
    }

    fun resolveConfinedAvatarFile(context: Context, existingPath: String?): File? {
        val candidatePath = existingPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val avatarDir = File(context.applicationContext.filesDir, AVATAR_DIR)
        val candidate = File(candidatePath)
        if (!isPathInsideDirectory(avatarDir, candidate)) return null
        val fileName = candidate.name
        if (!fileName.startsWith("avatar_") || !fileName.endsWith(".jpg")) return null
        return candidate.takeIf { it.isFile }
    }

    suspend fun savePickedAvatar(
        context: Context,
        userId: String,
        sourceUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(sourceUri)?.lowercase(Locale.US)
            require(mimeType == null || mimeType.startsWith("image/")) {
                "Unsupported file type for profile photo"
            }

            context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { afd ->
                if (afd.length > MAX_SOURCE_BYTES) {
                    error("Selected image exceeds maximum allowed size")
                }
            }

            val safeId = userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "user" }
            val dir = File(context.filesDir, AVATAR_DIR).apply { mkdirs() }
            val outFile = File(dir, "avatar_${safeId}_${System.currentTimeMillis()}.jpg")
            require(isPathInsideDirectory(dir, outFile)) {
                "Invalid avatar destination path"
            }

            val rawBitmap = decodeScaledBitmap(context, sourceUri)
                ?: error("Unable to read selected image")
            val squareBitmap = centerCropAndScale(rawBitmap, MAX_AVATAR_PX)
            if (squareBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            FileOutputStream(outFile).use { stream ->
                squareBitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            }
            squareBitmap.recycle()

            // Clean up any previous avatar files for this user after the new image succeeds
            dir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("avatar_${safeId}_") && existing.canonicalFile != outFile.canonicalFile) {
                    runCatching { existing.delete() }
                }
            }

            outFile.absolutePath
        }
    }

    fun deleteSavedAvatar(context: Context, userId: String, existingPath: String?) {
        runCatching {
            resolveConfinedAvatarFile(context, existingPath)?.delete()
            val safeId = userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "user" }
            val dir = File(context.filesDir, AVATAR_DIR)
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith("avatar_${safeId}_") && isPathInsideDirectory(dir, file)) {
                    file.delete()
                }
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > MAX_SOURCE_DIMENSION) {
                    error("Selected image dimensions are too large")
                }
                if (maxDim > MAX_AVATAR_PX * 2) {
                    val scale = (MAX_AVATAR_PX * 2).toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0 ||
                boundsOpts.outWidth > MAX_SOURCE_DIMENSION || boundsOpts.outHeight > MAX_SOURCE_DIMENSION
            ) {
                return null
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > MAX_AVATAR_PX * 2 ||
                boundsOpts.outHeight / sampleSize > MAX_AVATAR_PX * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }
    }

    private fun centerCropAndScale(source: Bitmap, targetSizePx: Int): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val xOffset = ((source.width - side) / 2).coerceAtLeast(0)
        val yOffset = ((source.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(source, xOffset, yOffset, side, side)
        return if (side > targetSizePx) {
            val scaled = Bitmap.createScaledBitmap(cropped, targetSizePx, targetSizePx, true)
            if (scaled !== cropped) cropped.recycle()
            scaled
        } else {
            cropped
        }
    }
}
