package com.pcxx.food.common

import org.springframework.http.HttpStatus

/** 业务错误码：code 供客户端做错误映射，message 面向用户。 */
enum class ErrorCode(val status: HttpStatus, val code: Int, val defaultMessage: String) {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, 40000, "请求参数错误"),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, 40001, "输入校验未通过"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40100, "请先登录"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, 40101, "用户名或密码错误"),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, 40102, "登录已过期，请重新登录"),
    FORBIDDEN(HttpStatus.FORBIDDEN, 40300, "没有权限执行此操作"),
    NOT_FOUND(HttpStatus.NOT_FOUND, 40400, "资源不存在"),
    USERNAME_TAKEN(HttpStatus.CONFLICT, 40901, "用户名已被占用"),
    CONFLICT(HttpStatus.CONFLICT, 40900, "操作冲突"),
    ORDER_NOT_PAYABLE(HttpStatus.CONFLICT, 40902, "该订单当前状态不支持支付"),
    PAYMENT_FAILED(HttpStatus.BAD_REQUEST, 40002, "支付失败"),
    SMS_CODE_INVALID(HttpStatus.BAD_REQUEST, 40003, "验证码错误或已过期"),
    SMS_TOO_FAST(HttpStatus.TOO_MANY_REQUESTS, 42901, "验证码发送太频繁"),
    SMS_SEND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "短信发送失败"),
    PHONE_TAKEN(HttpStatus.CONFLICT, 40903, "手机号已被占用"),
    INTERNAL(HttpStatus.INTERNAL_SERVER_ERROR, 50000, "服务器内部错误")
}

/** 类型化业务异常：客户端只看到 code + message，不暴露堆栈。 */
class AppException(
    val errorCode: ErrorCode,
    message: String? = null,
    val details: Map<String, Any?> = emptyMap()
) : RuntimeException(message ?: errorCode.defaultMessage)
