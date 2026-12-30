package top.uxjl.echo.util

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import java.io.File
import java.io.FileOutputStream

object NotificationMediaStore {
    private const val MEDIA_DIR = "media"
    private const val MAX_EDGE_PX = 1280
    private const val WEBP_QUALITY = 82
    private const val MAX_CACHE_FILES = 300
    private const val MAX_CACHE_BYTES = 50L * 1024L * 1024L

    fun extractAndSaveImage(context: Context, extras: Bundle, timestamp: Long): String? {
        var outFile: File? = null
        return try {
            val bitmap = extractBitmap(context, extras) ?: return null
            if (bitmap.isRecycled) return null
            val scaled = scaleDownIfNeeded(bitmap, MAX_EDGE_PX)
            val dir = File(context.filesDir, MEDIA_DIR).apply { if (!exists()) mkdirs() }
            val fileName = "img_${timestamp}_${System.nanoTime() and 0xFFFF}.webp"
            val target = File(dir, fileName)
            outFile = target
            val compressed = FileOutputStream(target).use { fos ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(format, WEBP_QUALITY, fos)
            }
            if (scaled !== bitmap) {
                scaled.recycle()
            }
            if (!compressed || !target.exists() || target.length() <= 0L) {
                target.delete()
                return null
            }
            pruneCacheIfNeeded(dir)
            "$MEDIA_DIR/$fileName"
        } catch (_: Throwable) {
            try { outFile?.delete() } catch (_: Throwable) {}
            null
        }
    }

    private fun pruneCacheIfNeeded(dir: File) {
        try {
            val files = dir.listFiles()?.filter { it.isFile } ?: return
            var totalBytes = files.sumOf { it.length() }
            if (files.size <= MAX_CACHE_FILES && totalBytes <= MAX_CACHE_BYTES) return
            val sorted = files.sortedBy { it.lastModified() }
            var remaining = files.size
            for (f in sorted) {
                if (remaining <= MAX_CACHE_FILES && totalBytes <= MAX_CACHE_BYTES) break
                val len = f.length()
                if (f.delete()) {
                    remaining--
                    totalBytes -= len
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun resolveSafeMediaFile(context: Context, relativePath: String?): File? {
        if (relativePath.isNullOrBlank() || relativePath.startsWith("/") || relativePath.startsWith("\\")) return null
        return try {
            val mediaRoot = File(context.filesDir, MEDIA_DIR).canonicalPath + File.separator
            val candidate = File(context.filesDir, relativePath)
            if (candidate.canonicalPath.startsWith(mediaRoot)) candidate else null
        } catch (_: Throwable) {
            null
        }
    }

    fun resolveFile(context: Context, relativePath: String?): File? {
        val file = resolveSafeMediaFile(context, relativePath) ?: return null
        return if (file.exists() && file.isFile) file else null
    }

    fun deleteFile(context: Context, relativePath: String?) {
        val file = resolveSafeMediaFile(context, relativePath) ?: return
        try {
            file.delete()
        } catch (_: Throwable) {
        }
    }

    fun totalCacheBytes(context: Context): Long {
        val dir = File(context.filesDir, MEDIA_DIR)
        if (!dir.exists() || !dir.isDirectory) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun clearAllCache(context: Context): Int {
        val dir = File(context.filesDir, MEDIA_DIR)
        if (!dir.exists() || !dir.isDirectory) return 0
        var removed = 0
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.delete()) removed++
        }
        return removed
    }

    fun decodeSampledBitmap(file: File, maxEdge: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val srcMax = maxOf(opts.outWidth, opts.outHeight)
            var sampleSize = 1
            while (srcMax / sampleSize > maxEdge * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractBitmap(context: Context, extras: Bundle): Bitmap? {
        // 1. API 31+ EXTRA_PICTURE_ICON (screenshots & BigPictureStyle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(Notification.EXTRA_PICTURE_ICON, Icon::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable<Icon>(Notification.EXTRA_PICTURE_ICON)
            }
            if (icon != null) {
                icon.loadDrawable(context)?.let { drawableToBitmap(it) }?.let { return it }
            }
        }

        // 2. Classic EXTRA_PICTURE Bitmap (screenshots & rich media notifications)
        @Suppress("DEPRECATION")
        val pictureObj = extras.get(Notification.EXTRA_PICTURE)
        if (pictureObj is Bitmap && !pictureObj.isRecycled) {
            return pictureObj
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pictureObj is Icon) {
            pictureObj.loadDrawable(context)?.let { drawableToBitmap(it) }?.let { return it }
        }

        // 3. MessagingStyle image attachment URI (if granted read access)
        @Suppress("DEPRECATION")
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (messages != null) {
            for (item in messages.reversed()) {
                val bundle = item as? Bundle ?: continue
                val mime = bundle.getString("type") ?: continue
                if (!mime.startsWith("image/")) continue
                @Suppress("DEPRECATION")
                val uri = bundle.getParcelable<Uri>("uri") ?: continue
                if (!uri.scheme.equals("content", ignoreCase = true)) continue
                decodeUriBitmap(context, uri)?.let { return it }
            }
        }

        return null
    }

    private fun decodeUriBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val srcMax = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            if (srcMax > 0) {
                while (srcMax / sampleSize > MAX_EDGE_PX * 2) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxEdge: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge || w <= 0 || h <= 0) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return drawable.bitmap
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 512
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 512
        val bmp = Bitmap.createBitmap(
            w.coerceAtMost(MAX_EDGE_PX),
            h.coerceAtMost(MAX_EDGE_PX),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
