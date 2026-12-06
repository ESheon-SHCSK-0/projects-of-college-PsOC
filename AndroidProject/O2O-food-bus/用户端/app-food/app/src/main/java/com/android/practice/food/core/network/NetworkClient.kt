package com.android.practice.food.core.network

import android.content.Context
import com.android.practice.food.BuildConfig
import com.android.practice.food.data.api.ApiService
import com.android.practice.food.data.model.ApiEnvelope
import com.android.practice.food.data.model.TokenPair
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock

/** 网络客户端：统一 Base URL、令牌附加、401 自动刷新重试、统一解包。 */
object NetworkClient {

    private lateinit var tokenStore: TokenStore
    private lateinit var moshi: Moshi
    private val refreshLock = ReentrantLock()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /** 对外暴露的 API 服务（属性形式，仓库层直接 NetworkClient.api.xxx）。 */
    lateinit var api: ApiService
        private set

    fun init(context: Context) {
        tokenStore = TokenStore(context.applicationContext)
        moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenStore))
            .addInterceptor(RefreshInterceptor(tokenStore, moshi, refreshLock))
            .addInterceptor(logging)
            .build()

        api = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ApiService::class.java)
    }

    fun tokens(): TokenStore = tokenStore

    private class AuthInterceptor(private val store: TokenStore) : okhttp3.Interceptor {
        override fun intercept(chain: okhttp3.Interceptor.Chain): Response {
            val request = chain.request()
            val path = request.url.encodedPath
            val token = store.accessToken
            val newRequest = if (token.isNotEmpty() && !path.startsWith("/api/auth/")) {
                request.newBuilder().header("Authorization", "Bearer $token").build()
            } else request
            return chain.proceed(newRequest)
        }
    }

    /** 401 时并发安全地刷新并重放一次；刷新失败清理令牌。 */
    private class RefreshInterceptor(
        private val store: TokenStore,
        private val moshi: Moshi,
        private val lock: ReentrantLock
    ) : okhttp3.Interceptor {
        override fun intercept(chain: okhttp3.Interceptor.Chain): Response {
            val original = chain.request()
            if (original.url.encodedPath.startsWith("/api/auth/")) return chain.proceed(original)

            val response = chain.proceed(original)
            if (response.code != 401) return response
            response.close()

            val refreshed = try {
                lock.lock()
                try { doRefresh() } finally { lock.unlock() }
            } catch (e: Exception) { false }

            if (!refreshed) {
                store.clear()
                return chain.proceed(original)
            }
            val retry = original.newBuilder()
                .header("Authorization", "Bearer ${store.accessToken}")
                .build()
            return chain.proceed(retry)
        }

        private fun doRefresh(): Boolean {
            val refresh = store.refreshToken
            if (refresh.isEmpty()) return false
            val body = "{\"refreshToken\":\"$refresh\"}".toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(BuildConfig.API_BASE_URL + "api/auth/refresh")
                .post(body)
                .build()
            val standalone = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
            return standalone.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val text = resp.body?.string() ?: return false
                val type = moshi.adapter<ApiEnvelope<TokenPair>>(
                    Types.newParameterizedType(ApiEnvelope::class.java, TokenPair::class.java)
                )
                val env = type.fromJson(text) ?: return false
                if (env.code != 0 || env.data == null) return false
                store.save(env.data!!.accessToken, env.data!!.refreshToken)
                true
            }
        }
    }
}

/** 统一解包：code != 0 抛出 ApiException，交由 UI 映射为友好文案。 */
suspend inline fun <reified T> unwrap(crossinline call: suspend () -> ApiEnvelope<T>): T {
    val env = call()
    if (env.code != 0 || env.data == null) {
        val auth = env.code == 40100 || env.code == 40101 || env.code == 40102
        throw ApiException(env.code, friendlyMessage(env.code, env.message), isAuth = auth)
    }
    return env.data as T
}
