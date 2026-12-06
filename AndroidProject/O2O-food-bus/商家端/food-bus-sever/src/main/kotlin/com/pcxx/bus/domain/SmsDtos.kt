package com.pcxx.bus.domain

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class SendSmsCodeRequest(
    @field:NotBlank(message = "手机号不能为空")
    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号必须为 11 位中国大陆号码")
    val phone: String = "",

    @field:Pattern(
        regexp = "^(user_register|user_login|merchant_register|merchant_login|merchant_unbind|merchant_bind|merchant_delete)$",
        message = "验证码场景无效"
    )
    val scene: String = ""
)

data class SmsSendResult(
    val phone: String = "",
    val expiresIn: Int = 300,
    /** 仅在开发模式（未配置阿里云短信密钥或显式开启 SMS_DEV_MODE）返回，便于本地联调。 */
    val devCode: String? = null
)

data class RegisterBySmsRequest(
    @field:NotBlank(message = "手机号不能为空")
    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号必须为 11 位中国大陆号码")
    val phone: String = "",

    @field:NotBlank(message = "验证码不能为空")
    @field:Pattern(regexp = "^\\d{6}$", message = "验证码必须为 6 位数字")
    val code: String = "",

    @field:NotBlank(message = "用户名不能为空")
    @field:Size(min = 3, max = 20, message = "用户名长度需为 3-20 位")
    @field:Pattern(regexp = "^[A-Za-z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    val username: String = "",

    @field:NotBlank(message = "密码不能为空")
    @field:Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
    val password: String = "",

    val nickname: String? = null
)

data class LoginBySmsRequest(
    @field:NotBlank(message = "手机号不能为空")
    @field:Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号必须为 11 位中国大陆号码")
    val phone: String = "",

    @field:NotBlank(message = "验证码不能为空")
    @field:Pattern(regexp = "^\\d{6}$", message = "验证码必须为 6 位数字")
    val code: String = ""
)

/** 换绑手机号：同时提交旧号与新号的验证码，后端原子校验后更新。 */
data class ChangePhoneRequest(
    @field:NotBlank @field:Pattern(regexp = "^1[3-9]\\d{9}$") val oldPhone: String = "",
    @field:NotBlank @field:Pattern(regexp = "^\\d{6}$") val oldCode: String = "",
    @field:NotBlank @field:Pattern(regexp = "^1[3-9]\\d{9}$") val newPhone: String = "",
    @field:NotBlank @field:Pattern(regexp = "^\\d{6}$") val newCode: String = ""
)

/** 注销账号：短信验证码校验。 */
data class DeleteAccountRequest(
    @field:NotBlank @field:Pattern(regexp = "^1[3-9]\\d{9}$") val phone: String = "",
    @field:NotBlank @field:Pattern(regexp = "^\\d{6}$") val code: String = ""
)
