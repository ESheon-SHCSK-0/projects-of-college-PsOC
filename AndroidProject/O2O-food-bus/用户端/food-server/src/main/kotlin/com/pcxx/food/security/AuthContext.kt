package com.pcxx.food.security

/** 当前登录用户上下文（请求作用域）。 */
object AuthContext {
    private val tl = ThreadLocal.withInitial { 0L }

    fun set(userId: Long) { tl.set(userId) }
    fun get(): Long = tl.get()
    fun clear() { tl.remove() }
    fun require(): Long {
        val id = tl.get()
        if (id <= 0) throw com.pcxx.food.common.AppException(com.pcxx.food.common.ErrorCode.UNAUTHORIZED)
        return id
    }
}
