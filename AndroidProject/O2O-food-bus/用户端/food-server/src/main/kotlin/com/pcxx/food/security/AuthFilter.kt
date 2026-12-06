package com.pcxx.food.security

import com.fasterxml.jackson.databind.ObjectMapper
import com.pcxx.food.common.ApiResponse
import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.common.TraceContext
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * JWT 鉴权过滤器：对 api 路径中除白名单外的请求校验访问令牌。
 * 校验失败直接返回规范 JSON，不进入控制器。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class AuthFilter(
    private val jwt: JwtTokenProvider,
    private val objectMapper: ObjectMapper
) : OncePerRequestFilter() {

    private val openPaths = setOf(
        "/api/auth/register", "/api/auth/login", "/api/auth/refresh",
        "/api/auth/sms/send", "/api/auth/register-by-sms", "/api/auth/login-by-sms",
        "/api/health", "/api/ready", "/actuator/health", "/actuator/health/liveness",
        "/actuator/health/readiness", "/actuator/info"
    )

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val p = request.requestURI
        return !p.startsWith("/api/") && !p.startsWith("/actuator/")
    }

    override fun doFilterInternal(req: HttpServletRequest, res: HttpServletResponse, chain: FilterChain) {
        val path = req.requestURI
        if (req.method == "OPTIONS" || path in openPaths) {
            chain.doFilter(req, res)
            return
        }
        val header = req.getHeader("Authorization")
        if (header == null || !header.startsWith("Bearer ")) {
            writeError(res, ErrorCode.UNAUTHORIZED)
            return
        }
        try {
            val token = header.removePrefix("Bearer ").trim()
            val userId = jwt.parseAccess(token = token)
            AuthContext.set(userId)
            req.setAttribute("authUser", userId)
            chain.doFilter(req, res)
        } catch (e: AppException) {
            writeError(res, e.errorCode, e.message)
        } finally {
            AuthContext.clear()
        }
    }

    private fun writeError(res: HttpServletResponse, code: ErrorCode, msg: String? = null) {
        res.status = code.status.value()
        res.contentType = MediaType.APPLICATION_JSON_VALUE
        res.characterEncoding = "UTF-8"
        val body = ApiResponse.fail<Any>(code.code, msg ?: code.defaultMessage, TraceContext.current())
        res.writer.write(objectMapper.writeValueAsString(body))
    }
}
