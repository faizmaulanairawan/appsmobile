package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.min

object PhotoUtils {
    private const val MAX_AVATAR_PX = 224
    private const val JPEG_QUALITY = 76
    private const val MAX_BASE64_LEN = 62000

    /**
     * Reads an image selected via the zero-permission Android Photo Picker, center-crops it to a
     * square thumbnail, and encodes it as a compact JPEG Base64 string safe for Firestore storage.
     */
    fun encodeAvatarUriToBase64(context: Context, uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        val minDim = min(bounds.outWidth, bounds.outHeight)
        while (minDim / (sampleSize * 2) >= MAX_AVATAR_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val side = min(raw.width, raw.height)
        val x = ((raw.width - side) / 2).coerceAtLeast(0)
        val y = ((raw.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(raw, x, y, side, side)
        if (cropped != raw) raw.recycle()

        val scaled = if (side > MAX_AVATAR_PX) {
            Bitmap.createScaledBitmap(cropped, MAX_AVATAR_PX, MAX_AVATAR_PX, true).also {
                if (it != cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        var quality = JPEG_QUALITY
        var encoded: String
        while (true) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_LEN || quality <= 40) break
            quality -= 12
        }
        scaled.recycle()
        encoded.takeIf { it.length <= MAX_BASE64_LEN }
    }.getOrNull()

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
