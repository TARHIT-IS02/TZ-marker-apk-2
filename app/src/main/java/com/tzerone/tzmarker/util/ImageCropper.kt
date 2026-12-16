package com.tzerone.tzmarker.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ImageCropper {
    private const val TARGET_SIZE_PX = 192
    private const val FILE_NAME = "custom_bubble_icon.png"

    suspend fun saveCircularBubbleBitmap(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        var sourceBitmap: Bitmap? = null
        var circularBitmap: Bitmap? = null
        try {
            sourceBitmap = decodeSampledBitmap(context, uri) ?: return@withContext null
            val minSide = min(sourceBitmap.width, sourceBitmap.height).coerceAtLeast(1)
            val cropLeft = (sourceBitmap.width - minSide) / 2
            val cropTop = (sourceBitmap.height - minSide) / 2

            val output = Bitmap.createBitmap(TARGET_SIZE_PX, TARGET_SIZE_PX, Bitmap.Config.ARGB_8888)
            circularBitmap = output
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val radius = TARGET_SIZE_PX * 0.5f

            canvas.drawARGB(0, 0, 0, 0)
            canvas.drawCircle(radius, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

            val srcRect = Rect(cropLeft, cropTop, cropLeft + minSide, cropTop + minSide)
            val dstRect = Rect(0, 0, TARGET_SIZE_PX, TARGET_SIZE_PX)
            canvas.drawBitmap(sourceBitmap, srcRect, dstRect, paint)

            val outFile = File(context.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { stream ->
                output.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            outFile.absolutePath
        } catch (_: Throwable) {
            null
        } finally {
            sourceBitmap?.recycle()
            circularBitmap?.recycle()
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxDim = maxOf(w, h)
                if (maxDim > 512) {
                    val scale = 512f / maxDim
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, 512, 512)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
