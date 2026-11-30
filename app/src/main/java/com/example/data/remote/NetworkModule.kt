package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.LinkCheckResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class TokenHolder {
    private val tokenRef = AtomicReference<String?>(null)

    fun setToken(token: String?) {
        tokenRef.set(token)
    }

    fun getToken(): String? = tokenRef.get()
}

object NetworkModule {
    val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/') + "/"
    val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    val tokenHolder = TokenHolder()

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
            .header("apikey", publishableKey)
            .header("Accept", "application/json")

        val token = tokenHolder.getToken()
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        } else {
            builder.header("Authorization", "Bearer $publishableKey")
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
        else HttpLoggingInterceptor.Level.NONE
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val probeClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val authApi: SupabaseAuthApi = retrofit.create(SupabaseAuthApi::class.java)
    val restApi: SupabaseRestApi = retrofit.create(SupabaseRestApi::class.java)
    val edgeApi: SupabaseEdgeApi = retrofit.create(SupabaseEdgeApi::class.java)

    fun publicStorageUrl(bucket: String, path: String): String {
        return "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/$bucket/$path"
    }

    suspend fun probeVideoLink(url: String): LinkCheckResult = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return@withContext LinkCheckResult(
                url = trimmed,
                isReachable = false,
                statusCode = null,
                contentType = null,
                latencyMs = 0L,
                message = "لینکەکە دەبێت بە http:// یان https:// دەست پێبکات"
            )
        }
        val start = System.currentTimeMillis()
        try {
            val headRequest = Request.Builder().url(trimmed).head().build()
            probeClient.newCall(headRequest).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    val ct = resp.header("Content-Type")
                    return@withContext LinkCheckResult(
                        url = trimmed,
                        isReachable = true,
                        statusCode = resp.code,
                        contentType = ct,
                        latencyMs = latency,
                        message = "لینکەکە کاردەکات (${resp.code}) • ${latency}ms"
                    )
                }
                if (resp.code == 405 || resp.code == 403) {
                    val rangeReq = Request.Builder()
                        .url(trimmed)
                        .header("Range", "bytes=0-1023")
                        .get()
                        .build()
                    probeClient.newCall(rangeReq).execute().use { getResp ->
                        val getLatency = System.currentTimeMillis() - start
                        val ok = getResp.isSuccessful || getResp.code == 206
                        return@withContext LinkCheckResult(
                            url = trimmed,
                            isReachable = ok,
                            statusCode = getResp.code,
                            contentType = getResp.header("Content-Type"),
                            latencyMs = getLatency,
                            message = if (ok) "لینکەکە کاردەکات (${getResp.code}) • ${getLatency}ms"
                            else "هەڵەی وەڵامدانەوە: HTTP ${getResp.code}"
                        )
                    }
                }
                return@withContext LinkCheckResult(
                    url = trimmed,
                    isReachable = false,
                    statusCode = resp.code,
                    contentType = resp.header("Content-Type"),
                    latencyMs = latency,
                    message = "لینکەکە بەردەست نییە: HTTP ${resp.code}"
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            LinkCheckResult(
                url = trimmed,
                isReachable = false,
                statusCode = null,
                contentType = null,
                latencyMs = latency,
                message = e.localizedMessage ?: "هەڵە لە پشکنینی لینکدا"
            )
        }
    }
}
