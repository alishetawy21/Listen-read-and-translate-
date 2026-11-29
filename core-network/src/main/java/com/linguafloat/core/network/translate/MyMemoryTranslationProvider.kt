package com.linguafloat.core.network.translate

import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.provider.TranslationProvider
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class MyMemoryResponse(
  @Json(name = "responseData") val responseData: MyMemoryResponseData?,
  @Json(name = "responseStatus") val responseStatus: Int?,
)

data class MyMemoryResponseData(
  @Json(name = "translatedText") val translatedText: String?,
  @Json(name = "match") val match: Double?,
)

interface MyMemoryApi {
  @GET("get")
  suspend fun translate(
    @Query("q") query: String,
    @Query("langpair") langPair: String,
  ): MyMemoryResponse
}

/**
 * Free-first public REST translation provider (no hardcoded private API key).
 * Configurable base URL allows swapping in a custom gateway without changing core logic.
 */
class MyMemoryTranslationProvider(
  baseUrl: String = DEFAULT_BASE_URL,
) : TranslationProvider {

  override val id: String = "mymemory_rest"
  override val displayName: String = "MyMemory Public Translator"
  override val isOfflineCapable: Boolean = false

  private val api: MyMemoryApi by lazy {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val client = OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .addInterceptor(
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
      )
      .build()
    Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(client)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(MyMemoryApi::class.java)
  }

  override suspend fun translate(
    text: String,
    sourceLang: String?,
    targetLang: String?,
  ): Result<TranslationResult> {
    val clean = text.trim()
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Empty text"))
    val src = sourceLang ?: LanguageDetector.detectLanguageCode(clean)
    val dst = targetLang ?: LanguageDetector.oppositeLanguageCode(src)
    val pair = "${if (src == "en") "en-GB" else "ar"}|${if (dst == "en") "en-GB" else "ar"}"
    return try {
      val response = api.translate(query = clean, langPair = pair)
      val translated = response.responseData?.translatedText?.trim()
      if (!translated.isNullOrEmpty() && response.responseStatus == 200) {
        Result.success(
          TranslationResult(
            sourceText = clean,
            sourceLanguage = src,
            targetLanguage = dst,
            translatedText = translated,
            providerLabel = displayName,
            isOffline = false,
            confidenceNote = "Online REST translation (match ${(response.responseData.match ?: 0.0).let { "%.0f%%".format(it * 100) }})",
          )
        )
      } else {
        Result.failure(IllegalStateException("Online translation returned empty result."))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  companion object {
    const val DEFAULT_BASE_URL = "https://api.mymemory.translated.net/"
  }
}
