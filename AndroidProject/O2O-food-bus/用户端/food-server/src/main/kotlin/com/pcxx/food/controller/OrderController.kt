package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.*
import com.pcxx.food.security.AuthContext
import com.pcxx.food.service.OrderService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/orders")
class OrderController(private val orders: OrderService) {

    @GetMapping
    fun list(): ApiResponse<List<OrderVo>> = ApiResponse.ok(orders.listOrders(AuthContext.require()))

    @GetMapping("/recycle-bin")
    fun recycleBin(): ApiResponse<List<OrderVo>> = ApiResponse.ok(orders.recycleBin(AuthContext.require()))

    @PostMapping
    fun create(@Valid @RequestBody req: CreateOrderRequest): ApiResponse<OrderVo> =
        ApiResponse.ok(orders.createOrder(AuthContext.require(), req))

    @PostMapping("/batch-delete")
    fun batchDelete(@Valid @RequestBody req: BatchDeleteRequest): ApiResponse<BatchDeleteVo> =
        ApiResponse.ok(orders.batchSoftDelete(AuthContext.require(), req))

    @GetMapping("/{orderId}")
    fun detail(@PathVariable orderId: Long): ApiResponse<OrderVo> =
        ApiResponse.ok(orders.getOrder(AuthContext.require(), orderId))

    @PostMapping("/{orderId}/pay")
    fun pay(@PathVariable orderId: Long, @Valid @RequestBody req: PayRequest): ApiResponse<PayResultVo> =
        ApiResponse.ok(orders.pay(AuthContext.require(), orderId, req))

    @PostMapping("/{orderId}/cancel")
    fun cancel(@PathVariable orderId: Long): ApiResponse<OrderVo> =
        ApiResponse.ok(orders.cancel(AuthContext.require(), orderId))

    @DeleteMapping("/{orderId}")
    fun softDelete(@PathVariable orderId: Long): ApiResponse<Any> {
        orders.softDelete(AuthContext.require(), orderId)
        return ApiResponse.ok(true)
    }

    @PostMapping("/{orderId}/restore")
    fun restore(@PathVariable orderId: Long): ApiResponse<OrderVo> =
        ApiResponse.ok(orders.restore(AuthContext.require(), orderId))

    @DeleteMapping("/{orderId}/permanent")
    fun permanentDelete(@PathVariable orderId: Long): ApiResponse<Any> {
        orders.permanentDelete(AuthContext.require(), orderId)
        return ApiResponse.ok(true)
    }
}
