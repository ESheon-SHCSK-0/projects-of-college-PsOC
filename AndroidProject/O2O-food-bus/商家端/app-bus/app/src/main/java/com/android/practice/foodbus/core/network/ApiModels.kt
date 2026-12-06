package com.android.practice.foodbus.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ApiEnvelope<T>(
    val code: Int = 0,
    val message: String = "ok",
    val data: T? = null
)

@JsonClass(generateAdapter = true)
data class MerchantVo(
    val id: Long = 0,
    val username: String = "",
    val nickname: String? = null,
    val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    val accessToken: String = "",
    val merchant: MerchantVo = MerchantVo()
)

@JsonClass(generateAdapter = true)
data class LoginReq(val username: String, val password: String)

@JsonClass(generateAdapter = true)
data class RegisterReq(
    val username: String,
    val password: String,
    val nickname: String? = null,
    val phone: String? = null
)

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
    val password: String,
    val nickname: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginBySmsReq(val phone: String, val code: String)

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
data class AuditVo(
    val status: String = "pending",
    val certified: Boolean = false,
    val title: String = "审核认证（后续开发）",
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class ProductVo(
    val id: Long = 0,
    val storeId: Long = 0,
    val categoryId: Long = 0,
    val name: String = "",
    val description: String? = null,
    val imageUrl: String? = null,
    val price: Double = 0.0,
    val sales: Int = 0,
    val rating: Double = 5.0,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class StoreVo(
    val id: Long = 0,
    val name: String = "",
    val imageUrl: String? = null,
    val distanceKm: Double = 0.0,
    val openStatus: String = "open",
    val description: String? = null,
    val address: String? = null,
    val contactPhone: String? = null,
    val businessHours: String? = null,
    val logoUrl: String? = null,
    val addressImageUrl: String? = null,
    val manager: String? = null,
    val licenseNo: String? = null,
    val region: String? = null,
    val images: List<String> = emptyList(),
    val auditStatus: String = "pending",
    val auditRemark: String? = null,
    val createdAt: Long? = null,
    val productCount: Int = 0,
    val products: List<ProductVo> = emptyList(),
    val categories: List<CategoryVo> = emptyList(),
    val audit: AuditVo = AuditVo()
)

@JsonClass(generateAdapter = true)
data class StoreReq(
    val name: String,
    val manager: String,
    val licenseNo: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val logoUrl: String? = null,
    val addressImageUrl: String? = null,
    val address: String? = null,
    val region: String? = null,
    /** null 表示不改动相册；空列表表示清空。 */
    val images: List<String>? = null,
    val contactPhone: String? = null,
    val businessHours: String? = null
)

@JsonClass(generateAdapter = true)
data class UploadVo(val url: String = "")

@JsonClass(generateAdapter = true)
data class OpenStatusReq(val openStatus: String)

@JsonClass(generateAdapter = true)
data class ProductReq(
    val name: String,
    val price: Double,
    val description: String? = null,
    val imageUrl: String? = null,
    val categoryId: Long? = null,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class CategoryVo(
    val id: Long = 0,
    val name: String = "",
    val sortOrder: Int = 0,
    val productCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class CategoryReq(
    val name: String,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class MerchantOrderItemVo(
    val id: Long = 0,
    val productId: Long = 0,
    val name: String = "",
    val imageUrl: String? = null,
    val price: Double = 0.0,
    val quantity: Int = 0,
    val subtotal: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class MerchantOrderVo(
    val id: Long = 0,
    val orderNo: String = "",
    val userId: Long = 0,
    val storeId: Long = 0,
    val storeName: String = "",
    val totalAmount: Double = 0.0,
    val totalQuantity: Int = 0,
    val status: String = "",
    val statusText: String = "",
    val paymentMethod: String? = null,
    val discountAmount: Double = 0.0,
    val createdAt: Long = 0,
    val paidAt: Long? = null,
    val items: List<MerchantOrderItemVo> = emptyList()
)
