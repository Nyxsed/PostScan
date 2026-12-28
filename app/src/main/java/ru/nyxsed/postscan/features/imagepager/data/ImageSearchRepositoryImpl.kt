package ru.nyxsed.postscan.features.imagepager.data

import android.content.Context
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch
import ru.nyxsed.postscan.features.imagepager.domain.model.SearchImage
import ru.nyxsed.postscan.features.imagepager.domain.repository.ImageSearchRepository
import java.io.File
import java.io.IOException
import java.util.Locale

class ImageSearchRepositoryImpl(
    context: Context,
    private val okHttpClient: OkHttpClient,
) : ImageSearchRepository {

    private companion object {
        const val CACHE_DIR = "image_search"
        const val LENS_UPLOAD_URL = "https://lens.google.com/v3/upload"
        const val YANDEX_UPLOAD_URL = "https://yandex.com/images-apphost/image-download?cbird=1"
        const val YANDEX_SEARCH_URL = "https://yandex.ru/images/search?rpt=imageview&cbir_id="
        const val SAUCENAO_URL = "https://saucenao.com/search.php?output_type=2&db=999&numres=5"
    }

    private val cacheDir = File(context.cacheDir, CACHE_DIR)

    // для Lens редирект ведёт на страницу результатов, её адрес и нужен
    private val redirectlessClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    override suspend fun download(url: String): SearchImage = withContext(Dispatchers.IO) {
        val name = Integer.toHexString(url.hashCode())
        cacheDir.mkdirs()
        val existing = cacheDir.listFiles()?.firstOrNull { it.name.startsWith("$name.") && it.length() > 0 }
        if (existing != null) return@withContext SearchImage(existing, mimeTypeFor(existing.extension))

        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Image download failed: HTTP ${response.code}")
            val mimeType = response.header("Content-Type")
                ?.substringBefore(';')
                ?.trim()
                ?.takeIf { it.startsWith("image/") }
                ?: "image/jpeg"
            val file = File(cacheDir, "$name.${extensionFor(mimeType)}")
            response.body.byteStream().use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            if (file.length() == 0L) {
                file.delete()
                throw IOException("Empty image response")
            }
            // храним только последнюю картинку, чтобы кеш не рос
            cacheDir.listFiles()
                ?.filter { it.name != file.name }
                ?.forEach { it.delete() }
            SearchImage(file, mimeType)
        }
    }

    override suspend fun uploadToGoogleLens(image: SearchImage): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("encoded_image", image.file.name, image.file.asRequestBody(image.mediaType()))
            .build()
        val language = Locale.getDefault().language.ifBlank { "en" }
        val request = Request.Builder()
            .url("$LENS_UPLOAD_URL?hl=$language")
            .post(body)
            .build()
        redirectlessClient.newCall(request).execute().use { response ->
            val location = response.header("Location")
            if (response.isRedirect && !location.isNullOrBlank()) {
                location
            } else {
                throw IOException("Google Lens upload failed: HTTP ${response.code}")
            }
        }
    }

    override suspend fun uploadToYandex(image: SearchImage): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(YANDEX_UPLOAD_URL)
            .post(image.file.asRequestBody(image.mediaType()))
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Yandex upload failed: HTTP ${response.code}")
            val root = JsonParser.parseString(response.body.string()).asJsonObject
            val shard = root.get("image_shard")?.asString
            val imageId = root.get("image_id")?.asString
            if (shard.isNullOrBlank() || imageId.isNullOrBlank()) {
                throw IOException("Yandex upload returned no image id")
            }
            "$YANDEX_SEARCH_URL$shard/$imageId"
        }
    }

    override suspend fun uploadToSauceNao(image: SearchImage): List<ImageSearchMatch> =
        withContext(Dispatchers.IO) {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", image.file.name, image.file.asRequestBody(image.mediaType()))
                .build()
            val request = Request.Builder()
                .url(SAUCENAO_URL)
                .post(body)
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("SauceNAO upload failed: HTTP ${response.code}")
                SauceNaoParser.parse(response.body.string())
            }
        }

    private fun SearchImage.mediaType(): MediaType =
        mimeType.toMediaTypeOrNull() ?: "image/jpeg".toMediaType()

    private fun mimeTypeFor(extension: String): String = when (extension.lowercase(Locale.ROOT)) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        else -> "image/jpeg"
    }

    private fun extensionFor(mimeType: String): String = when (mimeType.lowercase(Locale.ROOT)) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "jpg"
    }
}
