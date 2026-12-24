package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.util.Base64
import android.widget.Toast
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.min

fun isValidHttpUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.isEmpty() ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
}

fun isDirectMediaStreamUrl(url: String): Boolean {
    val lower = url.trim().lowercase(Locale.US)
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    val pathPart = lower.substringBefore('?').substringBefore('#')
    return pathPart.endsWith(".mp4") ||
        pathPart.endsWith(".m3u8") ||
        pathPart.endsWith(".mkv") ||
        pathPart.endsWith(".webm") ||
        pathPart.endsWith(".mpd") ||
        pathPart.endsWith(".mov") ||
        pathPart.endsWith(".m4v")
}

fun openExternalUrl(context: Context, rawUrl: String, label: String = "link"): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) {
        Toast.makeText(context, "No $label URL available yet.", Toast.LENGTH_SHORT).show()
        return false
    }
    val safeUrl = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
        trimmed
    } else {
        Toast.makeText(context, "Invalid $label URL format.", Toast.LENGTH_SHORT).show()
        return false
    }
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open $label on this device.", Toast.LENGTH_SHORT).show()
        false
    }
}

fun sanitizeFileName(title: String): String {
    val cleaned = title.replace(Regex("[^a-zA-Z0-9._\\- ]"), "").trim().replace(Regex("\\s+"), "_")
    return cleaned.ifBlank { "flixora_media" }.take(80)
}

fun enqueueMediaDownload(
    context: Context,
    url: String,
    title: String
): Pair<Long?, String> {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return null to "No download link configured for this item."
    if (!trimmed.startsWith("https://", true) && !trimmed.startsWith("http://", true)) {
        return null to "Download link must start with https:// or http://"
    }
    return try {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return run {
                openExternalUrl(context, trimmed, "download")
                null to "Opened download link in browser."
            }
        val uri = Uri.parse(trimmed)
        val ext = uri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.US)
            ?.takeIf { it in listOf("mp4", "mkv", "webm", "mov", "zip", "m4v") }
            ?: "mp4"
        val fileName = "${sanitizeFileName(title)}.$ext"
        val request = DownloadManager.Request(uri)
            .setTitle(title)
            .setDescription("Downloading via Flixora")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Flixora/$fileName")
        val downloadId = dm.enqueue(request)
        downloadId to "Download started: $fileName"
    } catch (_: Exception) {
        val opened = openExternalUrl(context, trimmed, "download")
        if (opened) null to "Opened external download link."
        else null to "Could not start download."
    }
}

fun observeDownloadProgress(context: Context, downloadId: Long): Flow<DownloadStatus> = flow {
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
    if (dm == null) {
        emit(DownloadStatus(failed = true, message = "Download service unavailable"))
        return@flow
    }
    val query = DownloadManager.Query().setFilterById(downloadId)
    var done = false
    while (!done) {
        dm.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val soFarIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_PENDING
                val soFar = if (soFarIdx >= 0) cursor.getLong(soFarIdx) else 0L
                val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                val pct = if (total > 0) ((soFar * 100L) / total).toInt().coerceIn(0, 100) else 0
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        emit(DownloadStatus(isCompleted = true, progressPercent = 100, message = "Downloaded"))
                        done = true
                    }
                    DownloadManager.STATUS_FAILED -> {
                        emit(DownloadStatus(failed = true, message = "Failed — tap to retry"))
                        done = true
                    }
                    DownloadManager.STATUS_RUNNING -> {
                        emit(DownloadStatus(isDownloading = true, progressPercent = pct, message = if (pct > 0) "$pct%" else "Downloading..."))
                    }
                    else -> {
                        emit(DownloadStatus(isDownloading = true, progressPercent = pct, message = "Queued..."))
                    }
                }
            } else {
                done = true
            }
        } ?: run { done = true }
        if (!done) delay(700L)
    }
}.flowOn(Dispatchers.IO)

/**
 * Decodes, center-crops, downscales to 256x256, and JPEG-compresses an image picked via
 * Android Photo Picker so it fits cleanly inside Firestore (no Firebase Storage required).
 */
fun encodeAvatarToDataUri(context: Context, uri: Uri): String? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 512) sampleSize *= 2

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val cropSize = min(rawBitmap.width, rawBitmap.height)
        val x = (rawBitmap.width - cropSize) / 2
        val y = (rawBitmap.height - cropSize) / 2
        val square = Bitmap.createBitmap(rawBitmap, x, y, cropSize, cropSize)
        val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)

        val baos = ByteArrayOutputStream()
        var quality = 78
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > 95_000 && quality > 35) {
            baos.reset()
            quality -= 12
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        if (rawBitmap != square) rawBitmap.recycle()
        if (square != scaled) square.recycle()
        scaled.recycle()

        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    } catch (_: Exception) {
        null
    }
}

fun decodeDataUriBytes(dataUri: String): ByteArray? {
    return try {
        if (!dataUri.startsWith("data:image/")) return null
        val base64Part = dataUri.substringAfter("base64,", "")
        if (base64Part.isBlank()) return null
        Base64.decode(base64Part, Base64.DEFAULT)
    } catch (_: Exception) {
        null
    }
}

fun formatJoinedDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Recently joined"
    val fmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
    return fmt.format(date)
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}
