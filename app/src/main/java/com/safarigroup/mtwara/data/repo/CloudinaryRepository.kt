package com.safarigroup.mtwara.data.repo

import com.safarigroup.mtwara.BuildConfig
import com.safarigroup.mtwara.data.remote.CloudinaryApi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory





class CloudinaryRepository {
    private val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME
    private val uploadPreset = BuildConfig.CLOUDINARY_UPLOAD_PRESET

    private val api: CloudinaryApi? = if (cloudName.isBlank() || uploadPreset.isBlank()) {
        null
    } else {
        Retrofit.Builder()
            .baseUrl("https://api.cloudinary.com/v1_1/$cloudName/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryApi::class.java)
    }

    val isConfigured: Boolean get() = api != null

    suspend fun uploadImage(bytes: ByteArray, publicId: String): String =
        upload("image", bytes, "image/jpeg", "$publicId.jpg")

    suspend fun uploadAudio(bytes: ByteArray, publicId: String): String =
        upload("video", bytes, "audio/mp4", "$publicId.m4a")

    private suspend fun upload(resourceType: String, bytes: ByteArray, mime: String, filename: String): String {
        require(bytes.isNotEmpty()) { "Nothing to upload" }
        val service = api ?: error(
            "Cloudinary is not configured. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET to local.properties."
        )
        val filePart = MultipartBody.Part.createFormData(
            "file",
            filename,
            bytes.toRequestBody(mime.toMediaType()),
        )
        val presetPart = uploadPreset.toRequestBody("text/plain".toMediaType())
        val response = service.upload(resourceType, filePart, presetPart)
        return response.secure_url ?: response.url ?: error("Cloudinary upload failed")
    }
}
