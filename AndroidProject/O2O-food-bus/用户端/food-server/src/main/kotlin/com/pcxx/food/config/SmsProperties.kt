package com.pcxx.food.config

import org.springframework.stereotype.Component

/** 阿里云号码认证服务（短信认证）配置，全部通过环境变量注入；未配置密钥时自动进入本地开发模式。 */
@Component
class SmsProperties {
    /** 阿里云 AccessKey ID */
    val accessKeyId: String = env("ALIYUN_SMS_ACCESS_KEY_ID")
    /** 阿里云 AccessKey Secret */
    val accessKeySecret: String = env("ALIYUN_SMS_ACCESS_KEY_SECRET")
    /** 号码认证控制台「赠送签名配置」页展示的签名名称（不支持自定义签名） */
    val signName: String = env("ALIYUN_SMS_SIGN_NAME")
    /** 号码认证控制台「赠送模板配置」页展示的模板 CODE（需与赠送签名配套），用于注册/登录/注销 */
    val templateCode: String = env("ALIYUN_SMS_TEMPLATE_CODE")
    /** 换绑手机号场景专用模板 CODE（默认 100002） */
    val bindTemplateCode: String = env("ALIYUN_SMS_BIND_TEMPLATE_CODE").ifBlank { "100002" }
    val regionId: String = env("ALIYUN_SMS_REGION_ID").ifBlank { "cn-hangzhou" }
    /** 方案名称，留空则使用「默认方案」 */
    val schemeName: String = env("ALIYUN_SMS_SCHEME_NAME")
    /** 模板中验证码变量名，默认 code */
    val codeParamName: String = env("ALIYUN_SMS_CODE_PARAM").ifBlank { "code" }
    /** 模板其余参数，JSON 对象字符串，例如 {"min":"5"} */
    val extraTemplateParams: String = env("ALIYUN_SMS_TEMPLATE_PARAMS_EXTRA")
    /** 外部流水号，可选 */
    val outId: String = env("ALIYUN_SMS_OUT_ID")

    /** 验证码有效期（秒） */
    val ttlSeconds: Int = env("SMS_CODE_TTL_SECONDS").toIntOrNull()?.coerceIn(60, 1800) ?: 300

    /** 同一手机号+场景的发送间隔（秒） */
    val intervalSeconds: Int = env("SMS_SEND_INTERVAL_SECONDS").toIntOrNull()?.coerceIn(10, 3600) ?: 60

    /** 同一手机号+场景每天最多发送次数 */
    val dailyLimit: Int = env("SMS_DAILY_LIMIT").toIntOrNull()?.coerceIn(1, 50) ?: 10

    /** 验证码最大校验次数 */
    val maxAttempts: Int = env("SMS_MAX_ATTEMPTS").toIntOrNull()?.coerceIn(3, 10) ?: 5

    val configured: Boolean
        get() = listOf(accessKeyId, accessKeySecret, signName, templateCode).all { it.isNotBlank() }

    /** 未配置密钥，或显式设置 SMS_DEV_MODE=true 时，接口返回 devCode 且日志打印验证码。 */
    val devMode: Boolean
        get() = !configured || env("SMS_DEV_MODE").equals("true", ignoreCase = true)

    private fun env(name: String): String = System.getenv(name)?.trim().orEmpty()
}
