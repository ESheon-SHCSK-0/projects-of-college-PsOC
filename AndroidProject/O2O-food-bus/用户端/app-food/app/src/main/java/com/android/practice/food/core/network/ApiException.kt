package com.android.practice.food.core.network

/** 前端统一错误类型：把后端错误映射为可读文案。 */
class ApiException(
    val code: Int,
    message: String,
    val isNetwork: Boolean = false,
    val isAuth: Boolean = false
) : Exception(message)

/** 业务错误码 → 用户友好文案 */
fun friendlyMessage(code: Int, raw: String?): String = when (code) {
    40100, 40101, 40102 -> raw?.takeIf { it.isNotBlank() } ?: "登录已过期，请重新登录"
    40001 -> raw ?: "请检查输入内容"
    40002 -> raw ?: "支付失败，请重试"
    40400 -> raw ?: "内容不存在"
    40901 -> "用户名已被占用"
    40902 -> raw ?: "订单状态已变化，请刷新后重试"
    50000 -> "服务暂时不可用，请稍后再试"
    else -> raw?.takeIf { it.isNotBlank() } ?: "操作失败，请重试"
}
