package com.pcxx.bus.controller

import com.pcxx.bus.common.ApiResponse
import com.pcxx.bus.domain.*
import com.pcxx.bus.security.MerchantContext
import com.pcxx.bus.service.CategoryService
import com.pcxx.bus.service.MerchantOrderService
import com.pcxx.bus.service.MerchantService
import com.pcxx.bus.service.SmsCodeService
import com.pcxx.bus.service.ProductService
import com.pcxx.bus.service.StoreService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
class HealthController {
    @GetMapping("/api/health")
    fun health(): ApiResponse<Map<String, String>> = ApiResponse.ok(mapOf("status" to "UP", "service" to "food-bus-sever"))
}

@RestController
@RequestMapping("/api/merchant")
class MerchantController(
    private val service: MerchantService,
    private val sms: SmsCodeService
) {

    @PostMapping("/sms/send")
    fun sendSmsCode(@Valid @RequestBody req: SendSmsCodeRequest): ApiResponse<SmsSendResult> =
        ApiResponse.ok(sms.send(req.phone, req.scene))

    @PostMapping("/register-by-sms")
    fun registerBySms(@Valid @RequestBody req: RegisterBySmsRequest): ApiResponse<LoginResponse> =
        ApiResponse.ok(service.registerBySms(req))

    @PostMapping("/login-by-sms")
    fun loginBySms(@Valid @RequestBody req: LoginBySmsRequest): ApiResponse<LoginResponse> =
        ApiResponse.ok(service.loginBySms(req))

    @PostMapping("/register")
    fun register(@Valid @RequestBody req: RegisterRequest): ApiResponse<LoginResponse> = ApiResponse.ok(service.register(req))

    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): ApiResponse<LoginResponse> = ApiResponse.ok(service.login(req))

    @GetMapping("/profile")
    fun profile(): ApiResponse<MerchantVo> = ApiResponse.ok(service.profile(MerchantContext.get()))

    @PostMapping("/phone/change")
    fun changePhone(@Valid @RequestBody req: ChangePhoneRequest): ApiResponse<MerchantVo> =
        ApiResponse.ok(service.changePhone(MerchantContext.get(), req))

    @DeleteMapping("/account")
    fun deleteAccount(@Valid @RequestBody req: DeleteAccountRequest): ApiResponse<Any> {
        service.deleteAccount(MerchantContext.get(), req)
        return ApiResponse.ok(true)
    }
}

@RestController
@RequestMapping("/api/merchant/stores")
class StoreController(private val service: StoreService) {

    @GetMapping
    fun list(): ApiResponse<List<StoreVo>> = ApiResponse.ok(service.list(MerchantContext.get()))

    @GetMapping("/{storeId}")
    fun detail(@PathVariable storeId: Long): ApiResponse<StoreVo> =
        ApiResponse.ok(service.detail(MerchantContext.get(), storeId))

    @PostMapping
    fun create(@Valid @RequestBody req: StoreRequest): ApiResponse<StoreVo> =
        ApiResponse.ok(service.create(MerchantContext.get(), req))

    @PutMapping("/{storeId}")
    fun update(@PathVariable storeId: Long, @Valid @RequestBody req: StoreRequest): ApiResponse<StoreVo> =
        ApiResponse.ok(service.update(MerchantContext.get(), storeId, req))

    @PutMapping("/{storeId}/open-status")
    fun setOpenStatus(@PathVariable storeId: Long, @Valid @RequestBody req: OpenStatusRequest): ApiResponse<StoreVo> =
        ApiResponse.ok(service.setOpenStatus(MerchantContext.get(), storeId, req.openStatus))

    @DeleteMapping("/{storeId}")
    fun delete(@PathVariable storeId: Long): ApiResponse<Boolean> {
        service.delete(MerchantContext.get(), storeId)
        return ApiResponse.ok(true)
    }
}

@RestController
@RequestMapping("/api/merchant")
class ProductController(private val service: ProductService) {

    @GetMapping("/stores/{storeId}/products")
    fun list(@PathVariable storeId: Long): ApiResponse<List<ProductVo>> =
        ApiResponse.ok(service.list(MerchantContext.get(), storeId))

    @PostMapping("/stores/{storeId}/products")
    fun create(@PathVariable storeId: Long, @Valid @RequestBody req: ProductRequest): ApiResponse<ProductVo> =
        ApiResponse.ok(service.create(MerchantContext.get(), storeId, req))

    @PutMapping("/products/{productId}")
    fun update(@PathVariable productId: Long, @Valid @RequestBody req: ProductRequest): ApiResponse<ProductVo> =
        ApiResponse.ok(service.update(MerchantContext.get(), productId, req))

    @DeleteMapping("/products/{productId}")
    fun delete(@PathVariable productId: Long): ApiResponse<Boolean> {
        service.delete(MerchantContext.get(), productId)
        return ApiResponse.ok(true)
    }
}

@RestController
@RequestMapping("/api/merchant/stores/{storeId}/categories")
class CategoryController(private val service: CategoryService) {

    @GetMapping
    fun list(@PathVariable storeId: Long): ApiResponse<List<CategoryVo>> =
        ApiResponse.ok(service.list(MerchantContext.get(), storeId))

    @PostMapping
    fun create(@PathVariable storeId: Long, @Valid @RequestBody req: CategoryReq): ApiResponse<CategoryVo> =
        ApiResponse.ok(service.create(MerchantContext.get(), storeId, req))

    @PutMapping("/{cid}")
    fun update(@PathVariable storeId: Long, @PathVariable cid: Long,
               @Valid @RequestBody req: CategoryReq): ApiResponse<CategoryVo> =
        ApiResponse.ok(service.update(MerchantContext.get(), storeId, cid, req))

    @DeleteMapping("/{cid}")
    fun delete(@PathVariable storeId: Long, @PathVariable cid: Long): ApiResponse<Any> {
        service.delete(MerchantContext.get(), storeId, cid)
        return ApiResponse.ok(true)
    }
}

@RestController
@RequestMapping("/api/merchant/orders")
class MerchantOrderController(private val service: MerchantOrderService) {

    @GetMapping
    fun list(): ApiResponse<List<MerchantOrderVo>> = ApiResponse.ok(service.listOrders(MerchantContext.get()))
}
