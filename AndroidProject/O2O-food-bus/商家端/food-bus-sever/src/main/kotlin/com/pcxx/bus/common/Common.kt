package com.pcxx.bus.common

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** 与点餐端保持一致的统一响应包装：code=0 表示成功。 */
data class ApiResponse<T>(
    val code: Int = 0,
    val message: String = "ok",
    val data: T? = null
) {
    companion object {
        fun <T> ok(data: T?): ApiResponse<T> = ApiResponse(0, "ok", data)
        fun <T> fail(code: Int, message: String): ApiResponse<T> = ApiResponse(code, message, null)
    }
}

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
    SMS_CODE_INVALID(HttpStatus.BAD_REQUEST, 40003, "验证码错误或已过期"),
    SMS_TOO_FAST(HttpStatus.TOO_MANY_REQUESTS, 42901, "验证码发送太频繁"),
    SMS_SEND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, 50001, "短信发送失败"),
    PHONE_TAKEN(HttpStatus.CONFLICT, 40903, "手机号已被占用"),
    INTERNAL(HttpStatus.INTERNAL_SERVER_ERROR, 50000, "服务器内部错误")
}

class AppException(
    val errorCode: ErrorCode,
    message: String? = null
) : RuntimeException(message ?: errorCode.defaultMessage)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(AppException::class)
    fun handleApp(e: AppException): ResponseEntity<ApiResponse<Any>> =
        ResponseEntity.status(e.errorCode.status)
            .body(ApiResponse.fail(e.errorCode.code, e.message ?: e.errorCode.defaultMessage))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(e: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Any>> {
        val msg = e.bindingResult.fieldErrors.firstOrNull()?.defaultMessage
            ?: ErrorCode.VALIDATION_FAILED.defaultMessage
        return ResponseEntity.badRequest().body(ApiResponse.fail(ErrorCode.VALIDATION_FAILED.code, msg))
    }

    @ExceptionHandler(Exception::class)
    fun handleOther(e: Exception): ResponseEntity<ApiResponse<Any>> {
        e.printStackTrace()
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.fail(ErrorCode.INTERNAL.code, "服务器内部错误：${e.message}"))
    }
}
