package com.example.chodocu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream

fun String.asTextBody(): RequestBody = toRequestBody("text/plain; charset=utf-8".toMediaType())

// Thu nhỏ (tối đa 1600px) + nén JPEG để mỗi ảnh nhỏ hơn giới hạn 5MB của server
fun uriToPart(ctx: Context, uri: Uri, index: Int): MultipartBody.Part? {
    val resolver = ctx.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
    bmp.recycle()
    val body = out.toByteArray().toRequestBody("image/jpeg".toMediaType())
    return MultipartBody.Part.createFormData("images", "img$index.jpg", body)
}
