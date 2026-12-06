package com.pcxx.bus.security

import com.fasterxml.jackson.databind.ObjectMapper
import com.pcxx.bus.common.ApiResponse
import com.pcxx.bus.common.AppException
import com.pcxx.bus.common.ErrorCode
import com.pcxx.bus.config.AppProperties
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.nio.charset.StandardCharsets
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

object MerchantContext {
    private val local = ThreadLocal<Long>()
    fun set(id: Long) { local.set(id) }
    fun get(): Long = local.get() ?: throw AppException(ErrorCode.UNAUTHORIZED)
    fun clear() = local.remove()
}

@Component
class MerchantJwt(private val props: AppProperties) {
    private val key: SecretKey = Keys.hmacShaKeyFor(props.jwt.secret.toByteArray(StandardCharsets.UTF_8))

    fun issue(merchantId: Long, username: String): String {
        val now = System.currentTimeMillis()
        return Jwts.builder()
            .subject(merchantId.toString())
            .claim("username", username)
            .claim("role", "merchant")
            .claim("type", "access")
            .id(UUID.randomUUID().toString())
            .issuedAt(Date(now))
            .expiration(Date(now + props.jwt.accessTtlMs))
            .signWith(key)
            .compact()
    }

    fun parse(token: String): Long = try {
        val claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
        if (claims["type"] != "access" || claims["role"] != "merchant") {
            throw AppException(ErrorCode.UNAUTHORIZED, "令牌类型错误")
        }
        claims.subject.toLongOrNull() ?: throw AppException(ErrorCode.UNAUTHORIZED, "无效令牌")
    } catch (e: ExpiredJwtException) {
        throw AppException(ErrorCode.TOKEN_EXPIRED, "登录已过期，请重新登录")
    } catch (e: AppException) {
        throw e
    } catch (e: Exception) {
        throw AppException(ErrorCode.UNAUTHORIZED, "无效令牌")
    }
}

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class MerchantAuthFilter(
    private val jwt: MerchantJwt,
    private val mapper: ObjectMapper
) : OncePerRequestFilter() {

    private val openPaths = setOf(
        "/api/merchant/register", "/api/merchant/login",
        "/api/merchant/sms/send", "/api/merchant/register-by-sms", "/api/merchant/login-by-sms",
        "/api/health", "/api/ready",
        "/actuator/health", "/actuator/health/liveness",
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
            write(res, ErrorCode.UNAUTHORIZED)
            return
        }
        try {
            val id = jwt.parse(header.removePrefix("Bearer ").trim())
            MerchantContext.set(id)
            req.setAttribute("authMerchant", id)
            chain.doFilter(req, res)
        } catch (e: AppException) {
            write(res, e.errorCode, e.message)
        } finally {
            MerchantContext.clear()
        }
    }

    private fun write(res: HttpServletResponse, code: ErrorCode, msg: String? = null) {
        res.status = code.status.value()
        res.contentType = MediaType.APPLICATION_JSON_VALUE
        res.characterEncoding = "UTF-8"
        res.writer.write(mapper.writeValueAsString(ApiResponse.fail<Any>(code.code, msg ?: code.defaultMessage)))
    }
}
