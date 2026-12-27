package com.safarigroup.mtwara.data.repo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File






class MediaRepository(private val context: Context, private val db: FirebaseFirestore) {
    private val dir = File(context.filesDir, "media").apply { mkdirs() }

    private fun doc(groupId: String, id: String) =
        db.collection(GroupRepository.GROUPS).document(groupId).collection(MEDIA).document(id)

    private fun cacheFile(id: String) = File(dir, id)

    fun url(groupId: String, id: String) = "$SCHEME://$groupId/$id"

    
    fun save(groupId: String, id: String, bytes: ByteArray, mime: String): String {
        require(bytes.size <= MAX_BYTES) { "File is too large to send (max ${MAX_BYTES / 1000} KB)" }
        cacheFile(id).writeBytes(bytes)
        doc(groupId, id).set(
            mapOf("data" to Blob.fromBytes(bytes), "mime" to mime, "createdAt" to FieldValue.serverTimestamp())
        )
        return url(groupId, id)
    }

    
    suspend fun file(url: String): File = withContext(Dispatchers.IO) {
        val (groupId, id) = parse(url) ?: error("Not a media URL: $url")
        val f = cacheFile(id)
        if (f.exists() && f.length() > 0) return@withContext f
        val blob = doc(groupId, id).get().await().getBlob("data") ?: error("Media not found")
        f.writeBytes(blob.toBytes())
        f
    }

    fun delete(groupId: String, id: String) {
        cacheFile(id).delete()
        doc(groupId, id).delete()
    }

    
    suspend fun compressImage(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val bitmap = decode(uri, MAX_IMAGE_SIDE)
        var quality = 80
        var side = MAX_IMAGE_SIDE
        var current = bitmap
        while (true) {
            val out = ByteArrayOutputStream()
            current.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            if (bytes.size <= TARGET_IMAGE_BYTES || (quality <= 40 && side <= 640)) return@withContext bytes
            if (quality > 50) quality -= 10 else {
                side = (side * 0.75).toInt()
                current = scale(bitmap, side)
            }
        }
        @Suppress("UNREACHABLE_CODE")
        ByteArray(0)
    }

    private fun decode(uri: Uri, maxSide: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val s = info.size
                val ratio = maxOf(s.width, s.height).toFloat() / maxSide
                if (ratio > 1f) decoder.setTargetSize((s.width / ratio).toInt(), (s.height / ratio).toInt())
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: error("Could not read image")
        return scale(bmp, maxSide)
    }

    private fun scale(bmp: Bitmap, maxSide: Int): Bitmap {
        val ratio = maxOf(bmp.width, bmp.height).toFloat() / maxSide
        if (ratio <= 1f) return bmp
        return Bitmap.createScaledBitmap(bmp, (bmp.width / ratio).toInt(), (bmp.height / ratio).toInt(), true)
    }

    companion object {
        const val SCHEME = "fsmedia"
        const val MEDIA = "media"
        const val MAX_BYTES = 900_000
        private const val TARGET_IMAGE_BYTES = 400_000
        private const val MAX_IMAGE_SIDE = 1600

        fun isMediaUrl(url: String?) = url?.startsWith("$SCHEME://") == true

        fun parse(url: String): Pair<String, String>? {
            if (!isMediaUrl(url)) return null
            val parts = url.removePrefix("$SCHEME://").split('/')
            return if (parts.size == 2) parts[0] to parts[1] else null
        }
    }
}
