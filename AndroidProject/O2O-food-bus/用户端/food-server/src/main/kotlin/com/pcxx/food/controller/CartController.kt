package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.AddCartRequest
import com.pcxx.food.domain.CartVo
import com.pcxx.food.domain.UpdateCartRequest
import com.pcxx.food.security.AuthContext
import com.pcxx.food.service.CartService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/cart")
class CartController(private val cart: CartService) {

    @GetMapping
    fun get(): ApiResponse<CartVo> = ApiResponse.ok(cart.getCart(AuthContext.require()))

    @PostMapping("/items")
    fun add(@Valid @RequestBody req: AddCartRequest): ApiResponse<CartVo> =
        ApiResponse.ok(cart.add(AuthContext.require(), req))

    @PutMapping("/items/{productId}")
    fun update(@PathVariable productId: Long, @Valid @RequestBody req: UpdateCartRequest): ApiResponse<CartVo> =
        ApiResponse.ok(cart.update(AuthContext.require(), productId, req))

    @DeleteMapping("/items/{productId}")
    fun remove(@PathVariable productId: Long): ApiResponse<CartVo> =
        ApiResponse.ok(cart.remove(AuthContext.require(), productId))

    @DeleteMapping
    fun clear(): ApiResponse<CartVo> = ApiResponse.ok(cart.clear(AuthContext.require()))
}
