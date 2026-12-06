package com.android.practice.food.data.api

import com.android.practice.food.data.model.*
import retrofit2.http.*

/** 后端 REST 接口定义，与 food-server 控制器一一对应。 */
interface ApiService {

    // 认证
    @POST("api/auth/register")
    suspend fun register(@Body req: RegisterReq): ApiEnvelope<UserVo>

    @POST("api/auth/login")
    suspend fun login(@Body req: LoginReq): ApiEnvelope<TokenPair>

    @POST("api/auth/sms/send")
    suspend fun sendSmsCode(@Body req: SendSmsCodeReq): ApiEnvelope<SmsCodeVo>

    @POST("api/auth/register-by-sms")
    suspend fun registerBySms(@Body req: RegisterBySmsReq): ApiEnvelope<TokenPair>

    @POST("api/auth/login-by-sms")
    suspend fun loginBySms(@Body req: LoginBySmsReq): ApiEnvelope<TokenPair>

    @POST("api/auth/refresh")
    suspend fun refresh(@Body req: RefreshReq): ApiEnvelope<TokenPair>

    @POST("api/auth/logout")
    suspend fun logout(@Body req: LogoutReq): ApiEnvelope<Any>

    // 用户
    @GET("api/user/profile")
    suspend fun profile(): ApiEnvelope<UserVo>

    @PUT("api/user/profile")
    suspend fun updateProfile(@Body req: ProfileUpdateReq): ApiEnvelope<UserVo>

    @POST("api/user/password")
    suspend fun changePassword(@Body req: PasswordReq): ApiEnvelope<Any>

    @POST("api/user/phone/change")
    suspend fun changePhone(@Body req: ChangePhoneReq): ApiEnvelope<UserVo>

    // DELETE 带请求体必须用 @HTTP(hasBody = true)，否则 Retrofit 会在运行时拒绝构造请求
    @HTTP(method = "DELETE", path = "api/user/account", hasBody = true)
    suspend fun deleteAccount(@Body req: DeleteAccountReq): ApiEnvelope<Any>

    // 门店 / 商品
    @GET("api/stores")
    suspend fun listStores(): ApiEnvelope<List<StoreVo>>

    @GET("api/stores/{storeId}")
    suspend fun storeDetail(@Path("storeId") storeId: Long): ApiEnvelope<StoreVo>

    // 购物车
    @GET("api/cart")
    suspend fun cart(): ApiEnvelope<CartVo>

    @POST("api/cart/items")
    suspend fun addCart(@Body req: AddCartReq): ApiEnvelope<CartVo>

    @PUT("api/cart/items/{productId}")
    suspend fun updateCart(@Path("productId") productId: Long, @Body req: UpdateCartReq): ApiEnvelope<CartVo>

    @DELETE("api/cart/items/{productId}")
    suspend fun removeCart(@Path("productId") productId: Long): ApiEnvelope<CartVo>

    @DELETE("api/cart")
    suspend fun clearCart(): ApiEnvelope<CartVo>

    // 订单
    @GET("api/orders")
    suspend fun orders(): ApiEnvelope<List<OrderVo>>

    @GET("api/orders/recycle-bin")
    suspend fun recycleBin(): ApiEnvelope<List<OrderVo>>

    @POST("api/orders")
    suspend fun createOrder(@Body req: CreateOrderReq): ApiEnvelope<OrderVo>

    @POST("api/orders/batch-delete")
    suspend fun batchDeleteOrders(@Body req: BatchDeleteReq): ApiEnvelope<BatchDeleteVo>

    @GET("api/orders/{orderId}")
    suspend fun orderDetail(@Path("orderId") orderId: Long): ApiEnvelope<OrderVo>

    @POST("api/orders/{orderId}/pay")
    suspend fun pay(@Path("orderId") orderId: Long, @Body req: PayReq): ApiEnvelope<PayResultVo>

    @POST("api/orders/{orderId}/cancel")
    suspend fun cancelOrder(@Path("orderId") orderId: Long): ApiEnvelope<OrderVo>

    @DELETE("api/orders/{orderId}")
    suspend fun deleteOrder(@Path("orderId") orderId: Long): ApiEnvelope<Any>

    @POST("api/orders/{orderId}/restore")
    suspend fun restoreOrder(@Path("orderId") orderId: Long): ApiEnvelope<OrderVo>

    @DELETE("api/orders/{orderId}/permanent")
    suspend fun permanentDeleteOrder(@Path("orderId") orderId: Long): ApiEnvelope<Any>

    // 优惠券
    @GET("api/coupons/status")
    suspend fun couponStatus(): ApiEnvelope<CouponStatusVo>

    @GET("api/coupons")
    suspend fun coupons(): ApiEnvelope<List<CouponVo>>

    @POST("api/coupons/draw")
    suspend fun drawCoupon(): ApiEnvelope<DrawCouponVo>

    // 地址
    @GET("api/addresses")
    suspend fun addresses(): ApiEnvelope<List<AddressVo>>

    @POST("api/addresses")
    suspend fun addAddress(@Body req: AddressReq): ApiEnvelope<AddressVo>

    @PUT("api/addresses/{id}")
    suspend fun updateAddress(@Path("id") id: Long, @Body req: AddressReq): ApiEnvelope<AddressVo>

    @PUT("api/addresses/{id}/default")
    suspend fun setDefaultAddress(@Path("id") id: Long): ApiEnvelope<AddressVo>

    @DELETE("api/addresses/{id}")
    suspend fun deleteAddress(@Path("id") id: Long): ApiEnvelope<Any>
}
