package com.pcxx.food.common

import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(AppException::class)
    fun handleApp(e: AppException): ResponseEntity<ApiResponse<Any>> {
        val body = ApiResponse.fail<Any>(
            e.errorCode.code, e.message ?: e.errorCode.defaultMessage,
            TraceContext.current(), e.details
        )
        if (e.errorCode.status.is5xxServerError) {
            log.error("业务异常 code={} traceId={}", e.errorCode.code, TraceContext.current(), e)
        } else {
            log.warn("业务异常 code={} msg={} traceId={}", e.errorCode.code, e.message, TraceContext.current())
        }
        return ResponseEntity.status(e.errorCode.status).body(body)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(e: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Any>> {
        val details = e.bindingResult.allErrors.associate { err ->
            val field = if (err is FieldError) err.field else err.objectName
            field to (err.defaultMessage ?: "无效")
        }
        val body = ApiResponse.fail<Any>(
            ErrorCode.VALIDATION_FAILED.code, ErrorCode.VALIDATION_FAILED.defaultMessage,
            TraceContext.current(), details
        )
        return ResponseEntity.status(ErrorCode.VALIDATION_FAILED.status).body(body)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(e: HttpMessageNotReadableException): ResponseEntity<ApiResponse<Any>> {
        val body = ApiResponse.fail<Any>(
            ErrorCode.BAD_REQUEST.code, "请求体格式错误", TraceContext.current()
        )
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.status).body(body)
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(e: MethodArgumentTypeMismatchException): ResponseEntity<ApiResponse<Any>> {
        val body = ApiResponse.fail<Any>(
            ErrorCode.BAD_REQUEST.code, "参数 ${e.name} 格式错误", TraceContext.current()
        )
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.status).body(body)
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNotFound(e: NoResourceFoundException): ResponseEntity<ApiResponse<Any>> {
        val body = ApiResponse.fail<Any>(ErrorCode.NOT_FOUND.code, "接口不存在", TraceContext.current())
        return ResponseEntity.status(ErrorCode.NOT_FOUND.status).body(body)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnknown(e: Exception): ResponseEntity<ApiResponse<Any>> {
        log.error("未处理异常 traceId={}", TraceContext.current(), e)
        val body = ApiResponse.fail<Any>(
            ErrorCode.INTERNAL.code, ErrorCode.INTERNAL.defaultMessage, TraceContext.current()
        )
        return ResponseEntity.status(ErrorCode.INTERNAL.status).body(body)
    }
}
