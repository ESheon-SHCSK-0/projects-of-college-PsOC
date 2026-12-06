package com.pcxx.food.common

/** 统一响应包装：成功时 code=0，失败时为具体业务码。 */
data class ApiResponse<T>(
    val code: Int = 0,
    val message: String = "ok",
    val data: T? = null,
    val traceId: String? = null
) {
    companion object {
        fun <T> ok(data: T?): ApiResponse<T> = ApiResponse(0, "ok", data)
        fun <T> ok(data: T?, traceId: String): ApiResponse<T> = ApiResponse(0, "ok", data, traceId)
        fun <T> fail(code: Int, message: String, traceId: String? = null, details: Map<String, Any?> = emptyMap()): ApiResponse<T> =
            ApiResponse(code, message, null, traceId)
    }
}

/** 分页/列表通用数据 */
data class Paged<T>(val items: List<T>, val total: Long, val page: Int, val pageSize: Int)
