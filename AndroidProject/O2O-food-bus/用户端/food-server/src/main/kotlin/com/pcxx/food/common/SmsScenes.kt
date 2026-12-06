package com.pcxx.food.common

/** 验证码场景：不同用途分开存储，避免一个场景的验证码被另一个入口复用。 */
object SmsScenes {
    const val USER_REGISTER = "user_register"
    const val USER_LOGIN = "user_login"
    /** 换绑手机号：验证旧手机号（解绑），使用模板 100002。 */
    const val USER_UNBIND = "user_unbind"
    /** 换绑手机号：验证新手机号（绑定），使用模板 100002。 */
    const val USER_BIND = "user_bind"
    /** 注销账号：短信验证，使用模板 100001。 */
    const val USER_DELETE = "user_delete"
    const val MERCHANT_REGISTER = "merchant_register"
    const val MERCHANT_LOGIN = "merchant_login"

    val ALL = setOf(
        USER_REGISTER, USER_LOGIN, USER_UNBIND, USER_BIND, USER_DELETE,
        MERCHANT_REGISTER, MERCHANT_LOGIN
    )

    /** 换绑场景使用独立模板 100002；其余使用通用验证码模板 100001。 */
    fun templateCodeFor(scene: String, defaultCode: String, bindCode: String): String =
        if (scene == USER_UNBIND || scene == USER_BIND) bindCode else defaultCode
}
