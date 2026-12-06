package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.AddressRequest
import com.pcxx.food.domain.AddressVo
import com.pcxx.food.security.AuthContext
import com.pcxx.food.service.AddressService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/addresses")
class AddressController(private val addresses: AddressService) {

    @GetMapping
    fun list(): ApiResponse<List<AddressVo>> = ApiResponse.ok(addresses.list(AuthContext.require()))

    @PostMapping
    fun create(@Valid @RequestBody req: AddressRequest): ApiResponse<AddressVo> =
        ApiResponse.ok(addresses.create(AuthContext.require(), req))

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody req: AddressRequest
    ): ApiResponse<AddressVo> = ApiResponse.ok(addresses.update(AuthContext.require(), id, req))

    @PutMapping("/{id}/default")
    fun setDefault(@PathVariable id: Long): ApiResponse<AddressVo> =
        ApiResponse.ok(addresses.setDefault(AuthContext.require(), id))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ApiResponse<Any> {
        addresses.delete(AuthContext.require(), id)
        return ApiResponse.ok(true)
    }
}
