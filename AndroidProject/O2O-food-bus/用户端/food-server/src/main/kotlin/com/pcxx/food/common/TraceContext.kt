package com.pcxx.food.common

/** 请求 ID 上下文（MDC + ThreadLocal 双写，便于日志串联）。 */
object TraceContext {
    private const val MDC_KEY = "traceId"
    private val tl = ThreadLocal.withInitial { "" }

    fun current(): String = tl.get()

    fun set(traceId: String) {
        tl.set(traceId)
        org.slf4j.MDC.put(MDC_KEY, traceId)
    }

    fun clear() {
        tl.remove()
        org.slf4j.MDC.remove(MDC_KEY)
    }
}
