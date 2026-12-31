package com.example.hazora.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class PhotoEvidenceResult(
    val localPath: String,
    val sha256: String,
    val sizeBytes: Long
)

object EvidencePhotoManager {
    private const val EVIDENCE_DIR = "hazora_evidence"
    private const val MAX_DIMENSION = 1280
    private const val JPEG_QUALITY = 80

    suspend fun saveFromUri(context: Context, uri: Uri): Result<PhotoEvidenceResult> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalArgumentException("Unable to read image stream"))
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: return@withContext Result.failure(IllegalArgumentException("Unsupported image format"))
                saveBitmapInternal(context, decoded)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveBitmap(context: Context, bitmap: Bitmap): Result<PhotoEvidenceResult> =
        withContext(Dispatchers.IO) {
            try {
                saveBitmapInternal(context, bitmap)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun saveBitmapInternal(context: Context, bitmap: Bitmap): Result<PhotoEvidenceResult> {
        val scaled = scaleDownIfNeeded(bitmap)
        val outStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outStream)
        val compressed = outStream.toByteArray()

        val digest = MessageDigest.getInstance("SHA-256").digest(compressed)
        val hashHex = digest.joinToString("") { "%02x".format(it) }

        val dir = File(context.filesDir, EVIDENCE_DIR).apply { mkdirs() }
        val file = File(dir, "ev_${UUID.randomUUID().toString().take(12)}.jpg")
        FileOutputStream(file).use { it.write(compressed) }

        return Result.success(
            PhotoEvidenceResult(
                localPath = file.absolutePath,
                sha256 = hashHex,
                sizeBytes = file.length()
            )
        )
    }

    private fun scaleDownIfNeeded(src: Bitmap): Bitmap {
        val maxSide = maxOf(src.width, src.height)
        if (maxSide <= MAX_DIMENSION) return src
        val ratio = MAX_DIMENSION.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).toInt().coerceAtLeast(1),
            (src.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
