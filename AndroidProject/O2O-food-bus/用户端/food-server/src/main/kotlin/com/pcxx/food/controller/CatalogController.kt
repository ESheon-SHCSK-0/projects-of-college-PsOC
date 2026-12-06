package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.StoreVo
import com.pcxx.food.service.CatalogService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/stores")
class CatalogController(private val catalog: CatalogService) {

    @GetMapping
    fun list(): ApiResponse<List<StoreVo>> = ApiResponse.ok(catalog.listStores())

    @GetMapping("/{storeId}")
    fun detail(@PathVariable storeId: Long): ApiResponse<StoreVo> =
        ApiResponse.ok(catalog.getStore(storeId))
}
