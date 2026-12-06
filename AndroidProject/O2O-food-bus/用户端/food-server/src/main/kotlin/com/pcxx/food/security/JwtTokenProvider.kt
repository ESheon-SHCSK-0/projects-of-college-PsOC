package com.pcxx.food.security

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.config.AppProperties
import io.jsonwebtoken.Claims
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Component
class JwtTokenProvider(private val appProperties: AppProperties) {

    private val key: SecretKey = Keys.hmacShaKeyFor(appProperties.jwt.secret.toByteArray(StandardCharsets.UTF_8))

    fun generateAccessToken(userId: Long, username: String): String {
        val now = System.currentTimeMillis()
        return Jwts.builder()
            .subject(userId.toString())
            .claim("username", username)
            .claim("type", "access")
            .id(UUID.randomUUID().toString())
            .issuedAt(Date(now))
            .expiration(Date(now + appProperties.jwt.accessTtlMs))
            .signWith(key)
            .compact()
    }

    fun generateRefreshToken(userId: Long): String {
        val now = System.currentTimeMillis()
        return Jwts.builder()
            .subject(userId.toString())
            .claim("type", "refresh")
            .id(UUID.randomUUID().toString())
            .issuedAt(Date(now))
            .expiration(Date(now + appProperties.jwt.refreshTtlMs))
            .signWith(key)
            .compact()
    }

    fun parse(token: String): Claims =
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
        } catch (e: ExpiredJwtException) {
            throw AppException(ErrorCode.TOKEN_EXPIRED, "登录已过期，请重新登录")
        } catch (e: Exception) {
            throw AppException(ErrorCode.UNAUTHORIZED, "无效令牌")
        }

    fun parseAccess(userId: Long? = null, token: String): Long {
        val claims = parse(token)
        if (claims["type"] != "access") throw AppException(ErrorCode.UNAUTHORIZED, "令牌类型错误")
        val id = claims.subject.toLongOrNull() ?: throw AppException(ErrorCode.UNAUTHORIZED, "无效令牌")
        if (userId != null && id != userId) throw AppException(ErrorCode.FORBIDDEN)
        return id
    }

    fun parseRefresh(token: String): Long {
        val claims = parse(token)
        if (claims["type"] != "refresh") throw AppException(ErrorCode.UNAUTHORIZED, "令牌类型错误")
        return claims.subject.toLongOrNull() ?: throw AppException(ErrorCode.UNAUTHORIZED, "无效令牌")
    }

    fun hashToken(token: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(StandardCharsets.UTF_8))
            .let { bytes -> bytes.joinToString("") { "%02x".format(it) } }
}
