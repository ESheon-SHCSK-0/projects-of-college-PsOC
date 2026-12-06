package com.android.practice.food.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** 统一响应包 */
@JsonClass(generateAdapter = true)
data class ApiEnvelope<T>(
    val code: Int = 0,
    val message: String = "ok",
    val data: T? = null,
    @Json(name = "traceId") val traceId: String? = null
)

@JsonClass(generateAdapter = true)
data class UserVo(
    val id: Long = 0,
    val username: String = "",
    val nickname: String? = null,
    val avatar: String? = null,
    val gender: String? = null,
    val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class TokenPair(
    @Json(name = "accessToken") val accessToken: String = "",
    @Json(name = "refreshToken") val refreshToken: String = "",
    @Json(name = "tokenType") val tokenType: String = "Bearer",
    @Json(name = "expiresIn") val expiresIn: Long = 0,
    val user: UserVo? = null
)

@JsonClass(generateAdapter = true)
data class StoreVo(
    val id: Long = 0,
    val name: String = "",
    @Json(name = "imageUrl") val imageUrl: String? = null,
    @Json(name = "distanceKm") val distanceKm: Double = 0.0,
    @Json(name = "openStatus") val openStatus: String = "open",
    val description: String? = null,
    val address: String? = null,
    @Json(name = "contactPhone") val contactPhone: String? = null,
    @Json(name = "businessHours") val businessHours: String? = null,
    @Json(name = "logoUrl") val logoUrl: String? = null,
    @Json(name = "addressImageUrl") val addressImageUrl: String? = null,
    val manager: String? = null,
    @Json(name = "licenseNo") val licenseNo: String? = null,
    val region: String? = null,
    val images: List<String> = emptyList(),
    val categories: List<CategoryVo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CategoryVo(
    val id: Long = 0,
    val name: String = "",
    val products: List<ProductVo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ProductVo(
    val id: Long = 0,
    val name: String = "",
    val description: String? = null,
    @Json(name = "imageUrl") val imageUrl: String? = null,
    val price: Double = 0.0,
    val sales: Int = 0,
    val rating: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class CartItemVo(
    @Json(name = "productId") val productId: Long = 0,
    val name: String = "",
    @Json(name = "imageUrl") val imageUrl: String? = null,
    val price: Double = 0.0,
    val quantity: Int = 0,
    val subtotal: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class CartVo(
    val items: List<CartItemVo> = emptyList(),
    @Json(name = "totalQuantity") val totalQuantity: Int = 0,
    @Json(name = "totalAmount") val totalAmount: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class OrderItemVo(
    @Json(name = "productId") val productId: Long = 0,
    val name: String = "",
    @Json(name = "imageUrl") val imageUrl: String? = null,
    val price: Double = 0.0,
    val quantity: Int = 0,
    val subtotal: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class OrderVo(
    val id: Long = 0,
    @Json(name = "orderNo") val orderNo: String = "",
    @Json(name = "storeId") val storeId: Long = 0,
    @Json(name = "storeName") val storeName: String? = null,
    @Json(name = "totalAmount") val totalAmount: Double = 0.0,
    @Json(name = "totalQuantity") val totalQuantity: Int = 0,
    val status: String = "pending_payment",
    @Json(name = "paymentMethod") val paymentMethod: String? = null,
    @Json(name = "payAmount") val payAmount: Double? = null,
    @Json(name = "createdAt") val createdAt: Long = 0,
    @Json(name = "paidAt") val paidAt: Long? = null,
    @Json(name = "expireAt") val expireAt: Long? = null,
    @Json(name = "remainingSeconds") val remainingSeconds: Long = 0,
    @Json(name = "couponId") val couponId: Long? = null,
    @Json(name = "couponTitle") val couponTitle: String? = null,
    @Json(name = "couponAmount") val couponAmount: Double? = null,
    @Json(name = "couponThreshold") val couponThreshold: Double? = null,
    @Json(name = "discountAmount") val discountAmount: Double = 0.0,
    @Json(name = "deletedAt") val deletedAt: Long? = null,
    @Json(name = "recycleRemainingDays") val recycleRemainingDays: Int = 0,
    val items: List<OrderItemVo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PayResultVo(
    @Json(name = "orderId") val orderId: Long = 0,
    @Json(name = "orderNo") val orderNo: String = "",
    val status: String = "",
    @Json(name = "paymentMethod") val paymentMethod: String = "",
    @Json(name = "payAmount") val payAmount: Double = 0.0,
    @Json(name = "paidAt") val paidAt: Long = 0
)

// ===== 请求体 =====
@JsonClass(generateAdapter = true)
data class RegisterReq(val username: String, val password: String)

@JsonClass(generateAdapter = true)
data class LoginReq(val username: String, val password: String)

@JsonClass(generateAdapter = true)
data class SendSmsCodeReq(val phone: String, val scene: String)

@JsonClass(generateAdapter = true)
data class SmsCodeVo(
    val phone: String = "",
    @Json(name = "expiresIn") val expiresIn: Int = 300,
    @Json(name = "devCode") val devCode: String? = null
)

@JsonClass(generateAdapter = true)
data class RegisterBySmsReq(
    val phone: String,
    val code: String,
    val username: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class LoginBySmsReq(val phone: String, val code: String)

@JsonClass(generateAdapter = true)
data class RefreshReq(@Json(name = "refreshToken") val refreshToken: String)

@JsonClass(generateAdapter = true)
data class LogoutReq(@Json(name = "refreshToken") val refreshToken: String)

@JsonClass(generateAdapter = true)
data class AddCartReq(@Json(name = "productId") val productId: Long, val quantity: Int)

@JsonClass(generateAdapter = true)
data class UpdateCartReq(val quantity: Int)

@JsonClass(generateAdapter = true)
data class CreateOrderReq(
    @Json(name = "storeId") val storeId: Long,
    @Json(name = "couponId") val couponId: Long? = null
)

@JsonClass(generateAdapter = true)
data class PayReq(@Json(name = "paymentMethod") val paymentMethod: String)

@JsonClass(generateAdapter = true)
data class BatchDeleteReq(val ids: List<Long>)

@JsonClass(generateAdapter = true)
data class BatchDeleteVo(val deleted: Int = 0, val skipped: Int = 0)

@JsonClass(generateAdapter = true)
data class ProfileUpdateReq(
    val nickname: String? = null,
    val avatar: String? = null,
    val gender: String? = null,
    val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class ChangePhoneReq(
    @Json(name = "oldPhone") val oldPhone: String,
    @Json(name = "oldCode") val oldCode: String,
    @Json(name = "newPhone") val newPhone: String,
    @Json(name = "newCode") val newCode: String
)

@JsonClass(generateAdapter = true)
data class DeleteAccountReq(
    val phone: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class PasswordReq(
    @Json(name = "oldPassword") val oldPassword: String,
    @Json(name = "newPassword") val newPassword: String
)

// ===== 优惠券 =====
@JsonClass(generateAdapter = true)
data class CouponVo(
    val id: Long = 0,
    val amount: Double = 0.0,
    val threshold: Double = 0.0,
    val title: String = "",
    @Json(name = "expireAt") val expireAt: Long = 0,
    val used: Boolean = false,
    @Json(name = "createdAt") val createdAt: Long = 0
)

@JsonClass(generateAdapter = true)
data class DrawCouponVo(
    val coupon: CouponVo = CouponVo(),
    @Json(name = "remainingToday") val remainingToday: Int = 0
)

@JsonClass(generateAdapter = true)
data class CouponStatusVo(
    @Json(name = "remainingToday") val remainingToday: Int = 0,
    @Json(name = "dailyLimit") val dailyLimit: Int = 5,
    val total: Int = 0
)

// ===== 地址 =====
@JsonClass(generateAdapter = true)
data class AddressVo(
    val id: Long = 0,
    @Json(name = "receiverName") val receiverName: String = "",
    val phone: String = "",
    @Json(name = "detailAddress") val detailAddress: String = "",
    val region: String? = null,
    @Json(name = "isDefault") val isDefault: Boolean = false,
    @Json(name = "createdAt") val createdAt: Long = 0,
    @Json(name = "updatedAt") val updatedAt: Long = 0
)

@JsonClass(generateAdapter = true)
data class AddressReq(
    @Json(name = "receiverName") val receiverName: String,
    val phone: String,
    @Json(name = "detailAddress") val detailAddress: String,
    val region: String? = null,
    @Json(name = "isDefault") val isDefault: Boolean = false
)
