package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null,
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "role") val role: String? = null,
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature") val temperature: Double = 0.5,
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int = 512
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

enum class GeminiFailureReason {
    INVALID_KEY,
    QUOTA_EXCEEDED,
    NETWORK_UNAVAILABLE,
    SERVER_OR_MODEL_ERROR,
    EMPTY_RESPONSE
}

sealed interface GeminiCallOutcome {
    data class Success(val text: String) : GeminiCallOutcome
    data class Failure(val reason: GeminiFailureReason, val detail: String = "") : GeminiCallOutcome
}

interface GeminiByokApi {

    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body body: GeminiGenerateRequest
    ): GeminiGenerateResponse

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/"

        fun create(): GeminiByokApi {
            // Explicitly omit HTTP body/header logging so user BYOK keys never appear in logs
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GeminiByokApi::class.java)
        }

        fun classifyException(throwable: Throwable): GeminiFailureReason {
            return when (throwable) {
                is HttpException -> when (throwable.code()) {
                    400, 401, 403 -> GeminiFailureReason.INVALID_KEY
                    429 -> GeminiFailureReason.QUOTA_EXCEEDED
                    else -> GeminiFailureReason.SERVER_OR_MODEL_ERROR
                }
                is IOException -> GeminiFailureReason.NETWORK_UNAVAILABLE
                else -> GeminiFailureReason.SERVER_OR_MODEL_ERROR
            }
        }
    }
}
