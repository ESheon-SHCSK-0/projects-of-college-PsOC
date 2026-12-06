package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController {

    @GetMapping("/api/health")
    fun health(): ApiResponse<Map<String, Any>> =
        ApiResponse.ok(mapOf("status" to "UP", "service" to "food-server", "ts" to System.currentTimeMillis()))

    @GetMapping("/api/ready")
    fun ready(): ApiResponse<Map<String, Any>> =
        ApiResponse.ok(mapOf("status" to "READY", "ts" to System.currentTimeMillis()))

    @GetMapping("/api/ping")
    fun ping(): ApiResponse<String> = ApiResponse.ok("pong")
}
