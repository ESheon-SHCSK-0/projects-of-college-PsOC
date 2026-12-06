package com.android.practice.foodbus.core.network

import android.content.Context
import com.android.practice.foodbus.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*

interface BusApiService {
    @POST("api/merchant/register")
    suspend fun register(@Body req: RegisterReq): ApiEnvelope<LoginResponse>

    @POST("api/merchant/login")
    suspend fun login(@Body req: LoginReq): ApiEnvelope<LoginResponse>

    @POST("api/merchant/sms/send")
    suspend fun sendSmsCode(@Body req: SendSmsCodeReq): ApiEnvelope<SmsCodeVo>

    @POST("api/merchant/register-by-sms")
    suspend fun registerBySms(@Body req: RegisterBySmsReq): ApiEnvelope<LoginResponse>

    @POST("api/merchant/login-by-sms")
    suspend fun loginBySms(@Body req: LoginBySmsReq): ApiEnvelope<LoginResponse>

    @GET("api/merchant/stores")
    suspend fun stores(): ApiEnvelope<List<StoreVo>>

    @GET("api/merchant/stores/{id}")
    suspend fun storeDetail(@Path("id") id: Long): ApiEnvelope<StoreVo>

    @POST("api/merchant/stores")
    suspend fun createStore(@Body req: StoreReq): ApiEnvelope<StoreVo>

    @PUT("api/merchant/stores/{id}")
    suspend fun updateStore(@Path("id") id: Long, @Body req: StoreReq): ApiEnvelope<StoreVo>

    @PUT("api/merchant/stores/{id}/open-status")
    suspend fun setOpenStatus(@Path("id") id: Long, @Body req: OpenStatusReq): ApiEnvelope<StoreVo>

    @DELETE("api/merchant/stores/{id}")
    suspend fun deleteStore(@Path("id") id: Long): ApiEnvelope<Boolean>

    @Multipart
    @POST("api/merchant/uploads")
    suspend fun upload(@Part file: MultipartBody.Part): ApiEnvelope<UploadVo>

    @POST("api/merchant/stores/{id}/products")
    suspend fun createProduct(@Path("id") id: Long, @Body req: ProductReq): ApiEnvelope<ProductVo>

    @PUT("api/merchant/products/{id}")
    suspend fun updateProduct(@Path("id") id: Long, @Body req: ProductReq): ApiEnvelope<ProductVo>

    @DELETE("api/merchant/products/{id}")
    suspend fun deleteProduct(@Path("id") id: Long): ApiEnvelope<Boolean>

    @GET("api/merchant/orders")
    suspend fun merchantOrders(): ApiEnvelope<List<MerchantOrderVo>>

    @POST("api/merchant/phone/change")
    suspend fun changePhone(@Body req: ChangePhoneReq): ApiEnvelope<MerchantVo>

    // DELETE 带请求体必须用 @HTTP(hasBody = true)，否则 Retrofit 会在运行时拒绝构造请求
    @HTTP(method = "DELETE", path = "api/merchant/account", hasBody = true)
    suspend fun deleteAccount(@Body req: DeleteAccountReq): ApiEnvelope<Any>

    @GET("api/merchant/profile")
    suspend fun merchantProfile(): ApiEnvelope<MerchantVo>

    @GET("api/merchant/stores/{id}/categories")
    suspend fun categories(@Path("id") storeId: Long): ApiEnvelope<List<CategoryVo>>

    @POST("api/merchant/stores/{id}/categories")
    suspend fun createCategory(@Path("id") storeId: Long, @Body req: CategoryReq): ApiEnvelope<CategoryVo>

    @PUT("api/merchant/stores/{id}/categories/{cid}")
    suspend fun updateCategory(@Path("id") storeId: Long, @Path("cid") cid: Long, @Body req: CategoryReq): ApiEnvelope<CategoryVo>

    @DELETE("api/merchant/stores/{id}/categories/{cid}")
    suspend fun deleteCategory(@Path("id") storeId: Long, @Path("cid") cid: Long): ApiEnvelope<Any>
}

object NetworkClient {
    lateinit var api: BusApiService
        private set

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val client = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val reqBuilder = chain.request().newBuilder()
                val path = chain.request().url.encodedPath
                if (!path.contains("/login") && !path.contains("/register") && !path.contains("/sms")) {
                    TokenStore.get(appContext)?.let { reqBuilder.addHeader("Authorization", "Bearer $it") }
                }
                val response = chain.proceed(reqBuilder.build())
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    val msg = Regex("\"message\"\\s*:\\s*\"([^\"]*)\"").find(raw)?.groupValues?.get(1)
                        ?: "请求失败（${response.code}）"
                    response.close()
                    throw ApiException(response.code, msg)
                }
                response
            }
            .addInterceptor(logging)
            .build()

        api = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(
                MoshiConverterFactory.create(
                    Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                )
            )
            .build()
            .create(BusApiService::class.java)
    }
}

suspend fun <T> unwrap(block: suspend () -> ApiEnvelope<T>): T {
    val envelope = block()
    if (envelope.code != 0) throw ApiException(envelope.code, envelope.message)
    return envelope.data ?: throw ApiException(200, "服务端未返回数据")
}
