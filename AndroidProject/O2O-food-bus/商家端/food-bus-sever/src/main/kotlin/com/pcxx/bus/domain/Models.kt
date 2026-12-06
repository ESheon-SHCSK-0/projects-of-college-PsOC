package com.pcxx.bus.domain

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class Merchant(
    val id: Long,
    val username: String,
    val passwordHash: String,
    val nickname: String?,
    val phone: String?,
    val createdAt: Long,
    val updatedAt: Long
)

data class MerchantVo(
    val id: Long,
    val username: String,
    val nickname: String?,
    val phone: String?
)

data class LoginResponse(
    val accessToken: String,
    val merchant: MerchantVo
)

data class RegisterRequest(
    @field:NotBlank(message = "用户名不能为空")
    @field:Size(min = 3, max = 20, message = "用户名长度需为 3-20 位")
    @field:Pattern(regexp = "^[A-Za-z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    val username: String = "",

    @field:NotBlank(message = "密码不能为空")
    @field:Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
    val password: String = "",

    val nickname: String? = null,

    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号必须为 11 位中国大陆号码")
    val phone: String? = null
)

data class LoginRequest(
    @field:NotBlank(message = "用户名不能为空") val username: String = "",
    @field:NotBlank(message = "密码不能为空") val password: String = ""
)

data class StoreVo(
    val id: Long,
    val name: String,
    val imageUrl: String?,
    val distanceKm: Double,
    val openStatus: String,
    val description: String?,
    val address: String?,
    val contactPhone: String?,
    val businessHours: String?,
    val logoUrl: String? = null,
    val addressImageUrl: String? = null,
    val manager: String? = null,
    val licenseNo: String? = null,
    val region: String? = null,
    val images: List<String> = emptyList(),
    val auditStatus: String,
    val auditRemark: String?,
    val createdAt: Long?,
    val productCount: Int = 0,
    val products: List<ProductVo> = emptyList(),
    val categories: List<CategoryVo> = emptyList(),
    val audit: AuditVo = AuditVo()
)

data class AuditVo(
    val status: String = "pending",
    val certified: Boolean = false,
    val title: String = "审核认证（后续开发）",
    val message: String = "认证功能正在开发中，当前店铺可正常展示与经营。"
)

data class ProductVo(
    val id: Long,
    val storeId: Long,
    val categoryId: Long,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val price: Double,
    val sales: Int,
    val rating: Double,
    val sortOrder: Int
)

data class CategoryVo(
    val id: Long,
    val name: String,
    val sortOrder: Int,
    val productCount: Int = 0
)

data class CategoryReq(
    @field:NotBlank(message = "分组名称不能为空")
    @field:Size(max = 30, message = "分组名称不能超过 30 字")
    val name: String = "",
    val sortOrder: Int = 0
)

data class StoreRequest(
    @field:NotBlank(message = "店铺名称不能为空")
    @field:Size(max = 40, message = "店铺名称不能超过 40 字")
    val name: String = "",
    @field:NotBlank(message = "负责人不能为空")
    @field:Size(max = 30, message = "负责人不能超过 30 字")
    val manager: String = "",
    val licenseNo: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val logoUrl: String? = null,
    val addressImageUrl: String? = null,
    val address: String? = null,
    val region: String? = null,
    /** null 表示本次请求不带相册（不改动）；空列表表示清空相册。 */
    val images: List<String>? = null,
    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "联系电话必须为 11 位中国大陆号码")
    val contactPhone: String? = null,
    val businessHours: String? = null
)

data class UploadVo(val url: String = "")

data class OpenStatusRequest(
    val openStatus: String = "open"
)

data class ProductRequest(
    @field:NotBlank(message = "商品名称不能为空")
    @field:Size(max = 60, message = "商品名称不能超过 60 字")
    val name: String = "",
    val description: String? = null,
    val imageUrl: String? = null,
    @field:DecimalMin(value = "0.01", message = "商品价格必须大于 0")
    val price: Double = 0.0,
    val categoryId: Long? = null,
    val sortOrder: Int = 0
)

// ===== 商家端订单 =====
data class MerchantOrderVo(
    val id: Long,
    val orderNo: String,
    val userId: Long,
    val storeId: Long,
    val storeName: String?,
    val totalAmount: Double,
    val totalQuantity: Int,
    val status: String,
    val statusText: String,
    val paymentMethod: String?,
    val discountAmount: Double,
    val createdAt: Long,
    val paidAt: Long?,
    val items: List<MerchantOrderItemVo> = emptyList()
)

data class MerchantOrderItemVo(
    val id: Long,
    val productId: Long,
    val name: String,
    val imageUrl: String?,
    val price: Double,
    val quantity: Int,
    val subtotal: Double
)
