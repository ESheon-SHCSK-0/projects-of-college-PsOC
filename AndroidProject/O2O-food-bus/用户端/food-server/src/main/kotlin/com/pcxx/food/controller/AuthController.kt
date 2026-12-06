package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.*
import com.pcxx.food.service.AuthService
import com.pcxx.food.service.SmsCodeService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val auth: AuthService,
    private val sms: SmsCodeService
) {

    @PostMapping("/sms/send")
    fun sendSmsCode(@Valid @RequestBody req: SendSmsCodeRequest): ApiResponse<SmsSendResult> =
        ApiResponse.ok(sms.send(req.phone, req.scene))

    @PostMapping("/register-by-sms")
    fun registerBySms(@Valid @RequestBody req: RegisterBySmsRequest): ApiResponse<TokenPair> =
        ApiResponse.ok(auth.registerBySms(req))

    @PostMapping("/login-by-sms")
    fun loginBySms(@Valid @RequestBody req: LoginBySmsRequest): ApiResponse<TokenPair> =
        ApiResponse.ok(auth.loginBySms(req))

    @PostMapping("/register")
    fun register(@Valid @RequestBody req: RegisterRequest): ApiResponse<UserVo> =
        ApiResponse.ok(auth.register(req))

    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): ApiResponse<TokenPair> =
        ApiResponse.ok(auth.login(req))

    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody req: RefreshRequest): ApiResponse<TokenPair> =
        ApiResponse.ok(auth.refresh(req))

    @PostMapping("/logout")
    fun logout(@RequestBody(required = false) req: Map<String, String>?): ApiResponse<Any> {
        auth.logout(req?.get("refreshToken"))
        return ApiResponse.ok(true)
    }
}
