package com.example.data.remote

import com.example.data.model.ImportedRecipeDraft
import com.example.data.model.RecipeImportParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class RecipeImportResult {
    data class Success(val draft: ImportedRecipeDraft) : RecipeImportResult()
    data class Failure(val error: RecipeImportError) : RecipeImportResult()
}

sealed class RecipeImportError {
    data object EmptyInput : RecipeImportError()
    data object InvalidUrl : RecipeImportError()
    data class HttpError(val code: Int) : RecipeImportError()
    data object NetworkError : RecipeImportError()
    data object NoRecipeFound : RecipeImportError()
}

/**
 * Safe OkHttp fetcher for importing recipes from public HTTP/HTTPS web pages.
 * Enforces scheme/host validation on both the initial URL and final redirected URL,
 * caps body reads to 2 MB, and parses schema.org/Recipe JSON-LD offline.
 */
class RecipeUrlImporter(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchAndParse(
        rawUrl: String,
        defaultTitle: String = RecipeImportParser.DEFAULT_RECIPE_TITLE
    ): RecipeImportResult = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return@withContext RecipeImportResult.Failure(RecipeImportError.EmptyInput)

        val validatedUrl = RecipeImportParser.normalizeAndValidateUrl(trimmed)
            ?: return@withContext RecipeImportResult.Failure(RecipeImportError.InvalidUrl)

        val request = Request.Builder()
            .url(validatedUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 OpenKitchen/2.6")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (RecipeImportParser.normalizeAndValidateUrl(finalUrl) == null) {
                    return@withContext RecipeImportResult.Failure(RecipeImportError.InvalidUrl)
                }
                if (!response.isSuccessful) {
                    return@withContext RecipeImportResult.Failure(RecipeImportError.HttpError(response.code))
                }
                val body = response.body ?: return@withContext RecipeImportResult.Failure(RecipeImportError.NoRecipeFound)
                val html = readCappedUtf8(body.byteStream(), MAX_RESPONSE_BYTES)
                val draft = RecipeImportParser.parseHtml(html, finalUrl, defaultTitle = defaultTitle)
                    ?: return@withContext RecipeImportResult.Failure(RecipeImportError.NoRecipeFound)
                RecipeImportResult.Success(draft)
            }
        } catch (_: IOException) {
            RecipeImportResult.Failure(RecipeImportError.NetworkError)
        } catch (_: IllegalArgumentException) {
            RecipeImportResult.Failure(RecipeImportError.InvalidUrl)
        }
    }

    private fun readCappedUtf8(stream: java.io.InputStream, maxBytes: Int): String {
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read == -1) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toString(Charsets.UTF_8.name())
    }

    companion object {
        private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024 // 2 MB cap

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addNetworkInterceptor { chain ->
                val hopUrl = chain.request().url.toString()
                if (RecipeImportParser.normalizeAndValidateUrl(hopUrl) == null) {
                    throw IllegalArgumentException("Disallowed redirect host")
                }
                chain.proceed(chain.request())
            }
            .build()
    }
}
