package com.pcxx.food.domain

import jakarta.validation.constraints.*

// ===== 认证 =====
data class RegisterRequest(
    @field:NotBlank(message = "用户名不能为空")
    @field:Size(min = 3, max = 32, message = "用户名长度需为 3-32 位")
    val username: String = "",

    @field:NotBlank(message = "密码不能为空")
    @field:Size(min = 6, max = 64, message = "密码长度需为 6-64 位")
    val password: String = ""
)

data class LoginRequest(
    @field:NotBlank(message = "用户名不能为空") val username: String = "",
    @field:NotBlank(message = "密码不能为空") val password: String = ""
)

data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val user: UserVo
)

data class RefreshRequest(
    @field:NotBlank val refreshToken: String = ""
)

data class UserVo(
    val id: Long,
    val username: String,
    val nickname: String?,
    val avatar: String?,
    val gender: String?,
    val phone: String?
)

// ===== 用户资料 =====
data class UpdateProfileRequest(
    @field:Size(max = 32) val nickname: String? = null,
    @field:Size(max = 512) val avatar: String? = null,
    val gender: String? = null,
    @field:Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式错误") val phone: String? = null
)

data class ChangePasswordRequest(
    @field:NotBlank val oldPassword: String = "",
    @field:Size(min = 6, max = 64) val newPassword: String = ""
)

// ===== 门店 / 商品 =====
data class StoreVo(
    val id: Long,
    val name: String,
    val imageUrl: String?,
    val distanceKm: Double,
    val openStatus: String,
    val description: String?,
    val address: String? = null,
    val contactPhone: String? = null,
    val businessHours: String? = null,
    val logoUrl: String? = null,
    val addressImageUrl: String? = null,
    val manager: String? = null,
    val licenseNo: String? = null,
    val region: String? = null,
    val images: List<String> = emptyList(),
    val categories: List<CategoryVo> = emptyList()
)

data class CategoryVo(
    val id: Long,
    val name: String,
    val products: List<ProductVo> = emptyList()
)

data class ProductVo(
    val id: Long,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val price: Double,
    val sales: Int,
    val rating: Double
)

// ===== 购物车 =====
data class AddCartRequest(
    @field:Positive(message = "商品 ID 无效") val productId: Long = 0,
    @field:Positive(message = "数量至少为 1") @field:Max(99) val quantity: Int = 1
)

data class UpdateCartRequest(
    @field:Positive val quantity: Int = 1
)

data class CartItemVo(
    val productId: Long,
    val name: String,
    val imageUrl: String?,
    val price: Double,
    val quantity: Int,
    val subtotal: Double
)

data class CartVo(
    val items: List<CartItemVo>,
    val totalQuantity: Int,
    val totalAmount: Double
)

// ===== 订单 =====
data class CreateOrderRequest(
    @field:Positive val storeId: Long = 0,
    val couponId: Long? = null
)

data class OrderItemVo(
    val productId: Long,
    val name: String,
    val imageUrl: String?,
    val price: Double,
    val quantity: Int,
    val subtotal: Double
)

data class OrderVo(
    val id: Long,
    val orderNo: String,
    val storeId: Long,
    val storeName: String?,
    val totalAmount: Double,
    val totalQuantity: Int,
    val status: String,
    val paymentMethod: String?,
    val payAmount: Double?,
    val createdAt: Long,
    val paidAt: Long?,
    val expireAt: Long?,
    val remainingSeconds: Long = 0,
    val couponId: Long? = null,
    val couponTitle: String? = null,
    val couponAmount: Double? = null,
    val couponThreshold: Double? = null,
    val discountAmount: Double = 0.0,
    val deletedAt: Long? = null,
    val recycleRemainingDays: Int = 0,
    val items: List<OrderItemVo> = emptyList()
)

data class BatchDeleteRequest(
    val ids: List<Long> = emptyList()
)

data class BatchDeleteVo(
    val deleted: Int = 0,
    val skipped: Int = 0
)

data class PayRequest(
    @field:NotBlank(message = "请选择支付方式")
    @field:Pattern(regexp = "wechat|alipay|unionpay", message = "支付方式无效")
    val paymentMethod: String = ""
)

data class PayResultVo(
    val orderId: Long,
    val orderNo: String,
    val status: String,
    val paymentMethod: String,
    val payAmount: Double,
    val paidAt: Long
)

// ===== 优惠券 =====
data class CouponVo(
    val id: Long,
    val amount: Double,
    val threshold: Double,
    val title: String,
    val expireAt: Long,
    val used: Boolean,
    val createdAt: Long
)

data class DrawCouponVo(
    val coupon: CouponVo,
    val remainingToday: Int
)

data class CouponStatusVo(
    @field:Min(0) val remainingToday: Int,
    @field:Min(0) val dailyLimit: Int = 5,
    @field:Min(0) val total: Int = 0
)

// ===== 地址 =====
data class AddressRequest(
    @field:NotBlank(message = "接收人姓名不能为空")
    @field:Size(max = 32, message = "姓名长度不能超过 32 位")
    val receiverName: String = "",

    @field:NotBlank(message = "手机号不能为空")
    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号必须是 11 位中国大陆号码")
    val phone: String = "",

    @field:NotBlank(message = "详细地址不能为空")
    @field:Size(max = 256, message = "详细地址长度不能超过 256 位")
    val detailAddress: String = "",

    val region: String? = null,

    val isDefault: Boolean = false
)

data class AddressVo(
    val id: Long,
    val receiverName: String,
    val phone: String,
    val detailAddress: String,
    val region: String? = null,
    val isDefault: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
