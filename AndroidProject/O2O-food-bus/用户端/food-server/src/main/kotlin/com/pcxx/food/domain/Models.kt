package com.pcxx.food.domain

/** 领域模型：服务层与仓储层之间传递，不依赖 HTTP 类型。 */
data class User(
    val id: Long,
    val username: String,
    val nickname: String?,
    val avatar: String?,
    val gender: String?,
    val phone: String?,
    val createdAt: Long
)

data class Store(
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
    val images: List<String> = emptyList()
)

data class Category(
    val id: Long,
    val storeId: Long,
    val name: String,
    val sortOrder: Int
)

data class Product(
    val id: Long,
    val storeId: Long,
    val categoryId: Long,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val price: Double,
    val sales: Int,
    val rating: Double
)

data class CartItem(
    val id: Long,
    val userId: Long,
    val productId: Long,
    val quantity: Int,
    val product: Product?
)

data class CartSummary(
    val items: List<CartItem>,
    val totalQuantity: Int,
    val totalAmount: Double
)

data class Order(
    val id: Long,
    val orderNo: String,
    val userId: Long,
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
    val couponId: Long? = null,
    val couponTitle: String? = null,
    val couponAmount: Double? = null,
    val couponThreshold: Double? = null,
    val discountAmount: Double = 0.0,
    val deletedAt: Long? = null,
    val items: List<OrderItem> = emptyList()
)

data class OrderItem(
    val id: Long,
    val orderId: Long,
    val productId: Long,
    val name: String,
    val imageUrl: String?,
    val price: Double,
    val quantity: Int,
    val subtotal: Double
)

/** 优惠券：amount 优惠金额，threshold 满减门槛，expireAt 到期时间戳 */
data class Coupon(
    val id: Long,
    val userId: Long,
    val amount: Double,
    val threshold: Double,
    val title: String,
    val expireAt: Long,
    val used: Boolean,
    val createdAt: Long
)

/** 收货地址 */
data class Address(
    val id: Long,
    val userId: Long,
    val receiverName: String,
    val phone: String,
    val detailAddress: String,
    val region: String? = null,
    val isDefault: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
