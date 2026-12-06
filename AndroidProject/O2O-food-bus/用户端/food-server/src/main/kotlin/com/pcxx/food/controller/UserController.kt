package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.ChangePasswordRequest
import com.pcxx.food.domain.ChangePhoneRequest
import com.pcxx.food.domain.DeleteAccountRequest
import com.pcxx.food.domain.UpdateProfileRequest
import com.pcxx.food.domain.UserVo
import com.pcxx.food.security.AuthContext
import com.pcxx.food.service.UserService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/user")
class UserController(private val users: UserService) {

    @GetMapping("/profile")
    fun profile(): ApiResponse<UserVo> = ApiResponse.ok(users.getProfile(AuthContext.require()))

    @PutMapping("/profile")
    fun update(@Valid @RequestBody req: UpdateProfileRequest): ApiResponse<UserVo> =
        ApiResponse.ok(users.updateProfile(AuthContext.require(), req))

    @PostMapping("/password")
    fun changePassword(@Valid @RequestBody req: ChangePasswordRequest): ApiResponse<Any> {
        users.changePassword(AuthContext.require(), req)
        return ApiResponse.ok(true)
    }

    @PostMapping("/phone/change")
    fun changePhone(@Valid @RequestBody req: ChangePhoneRequest): ApiResponse<UserVo> =
        ApiResponse.ok(users.changePhone(AuthContext.require(), req))

    @DeleteMapping("/account")
    fun deleteAccount(@Valid @RequestBody req: DeleteAccountRequest): ApiResponse<Any> {
        users.deleteAccount(AuthContext.require(), req)
        return ApiResponse.ok(true)
    }
}
