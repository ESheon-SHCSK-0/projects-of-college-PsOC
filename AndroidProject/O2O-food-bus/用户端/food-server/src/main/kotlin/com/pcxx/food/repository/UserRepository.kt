package com.pcxx.food.repository

import com.pcxx.food.infra.DbHelper

import com.pcxx.food.domain.User
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

@Repository
class UserRepository(private val jdbc: JdbcTemplate) {

    private val mapper = RowMapper { rs, _ ->
        User(
            id = rs.getLong("id"),
            username = rs.getString("username"),
            nickname = rs.getString("nickname"),
            avatar = rs.getString("avatar"),
            gender = rs.getString("gender"),
            phone = rs.getString("phone"),
            createdAt = rs.getLong("created_at")
        )
    }

    fun findById(id: Long): User? =
        jdbc.query("SELECT * FROM users WHERE id = ?", mapper, id).firstOrNull()

    fun findByUsername(username: String): User? =
        jdbc.query("SELECT * FROM users WHERE username = ?", mapper, username).firstOrNull()

    fun findByPhone(phone: String): User? =
        jdbc.query("SELECT * FROM users WHERE phone = ? LIMIT 1", mapper, phone).firstOrNull()

    fun existsByPhone(phone: String): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE phone = ?", Int::class.java, phone) ?: 0) > 0

    fun findCredentialByUsername(username: String): Pair<Long, String>? =
        jdbc.query(
            "SELECT id, password_hash FROM users WHERE username = ?",
            { rs, _ -> rs.getLong("id") to rs.getString("password_hash") }, username
        ).firstOrNull()

    fun create(username: String, passwordHash: String, phone: String? = null): User {
        val now = System.currentTimeMillis()
        jdbc.update(
            "INSERT INTO users(username, password_hash, nickname, phone, created_at, updated_at) VALUES (?,?,?,?,?,?)",
            username, passwordHash, username, phone?.trim()?.ifBlank { null }, now, now
        )
        val id = DbHelper.lastInsertId(jdbc)
        return findById(id)!!
    }

    fun updateProfile(id: Long, nickname: String?, avatar: String?, gender: String?, phone: String?): User {
        val current = findById(id) ?: error("用户不存在")
        jdbc.update(
            """UPDATE users SET nickname=?, avatar=?, gender=?, phone=?, updated_at=? WHERE id=?""",
            nickname ?: current.nickname,
            avatar ?: current.avatar,
            gender ?: current.gender,
            phone ?: current.phone,
            System.currentTimeMillis(), id
        )
        return findById(id)!!
    }

    fun updatePassword(id: Long, hash: String) {
        jdbc.update("UPDATE users SET password_hash=?, updated_at=? WHERE id=?", hash, System.currentTimeMillis(), id)
    }

    fun updatePhone(id: Long, phone: String) {
        jdbc.update("UPDATE users SET phone=?, updated_at=? WHERE id=?", phone, System.currentTimeMillis(), id)
    }

    fun existsByUsername(username: String): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Int::class.java, username) ?: 0) > 0

    // ===== 刷新令牌（服务端存储，哈希保存） =====
    fun saveRefreshToken(userId: Long, tokenHash: String, expiresAt: Long) {
        jdbc.update(
            "INSERT INTO refresh_tokens(user_id, token_hash, expires_at, created_at) VALUES (?,?,?,?)",
            userId, tokenHash, expiresAt, System.currentTimeMillis()
        )
    }

    fun findRefreshToken(tokenHash: String): RefreshRecord? =
        jdbc.query(
            "SELECT id, user_id, expires_at, revoked FROM refresh_tokens WHERE token_hash = ?",
            { rs, _ -> RefreshRecord(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("expires_at"), rs.getInt("revoked") == 1) },
            tokenHash
        ).firstOrNull()

    fun revokeRefreshToken(tokenHash: String) {
        jdbc.update("UPDATE refresh_tokens SET revoked=1 WHERE token_hash=?", tokenHash)
    }

    fun revokeAllRefreshTokens(userId: Long) {
        jdbc.update("UPDATE refresh_tokens SET revoked=1 WHERE user_id=?", userId)
    }

    // ===== 注销账号：按外键依赖顺序级联物理删除该用户所有数据 =====
    fun deleteAccountCascade(userId: Long) {
        jdbc.update("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE user_id=?)", userId)
        jdbc.update("DELETE FROM orders WHERE user_id=?", userId)
        jdbc.update("DELETE FROM cart_items WHERE user_id=?", userId)
        jdbc.update("DELETE FROM coupons WHERE user_id=?", userId)
        jdbc.update("DELETE FROM coupon_draws WHERE user_id=?", userId)
        jdbc.update("DELETE FROM addresses WHERE user_id=?", userId)
        jdbc.update("DELETE FROM refresh_tokens WHERE user_id=?", userId)
        jdbc.update("DELETE FROM users WHERE id=?", userId)
    }

    data class RefreshRecord(val id: Long, val userId: Long, val expiresAt: Long, val revoked: Boolean)
}
