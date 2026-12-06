package com.pcxx.bus.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.sql.PreparedStatement

@Repository
class SmsCodeRepository(private val jdbc: JdbcTemplate) {

    data class Record(
        val id: Long,
        val phone: String,
        val scene: String,
        val codeHash: String,
        val expiresAt: Long,
        val consumedAt: Long?,
        val attempts: Int,
        val createdAt: Long,
        val updatedAt: Long
    )

    private val mapper = { rs: java.sql.ResultSet, _: Int ->
        Record(
            id = rs.getLong("id"),
            phone = rs.getString("phone"),
            scene = rs.getString("scene"),
            codeHash = rs.getString("code_hash"),
            expiresAt = rs.getLong("expires_at"),
            consumedAt = rs.getObject("consumed_at")?.toString()?.toLongOrNull(),
            attempts = rs.getInt("attempts"),
            createdAt = rs.getLong("created_at"),
            updatedAt = rs.getLong("updated_at")
        )
    }

    fun latest(phone: String, scene: String): Record? =
        jdbc.query(
            "SELECT * FROM sms_codes WHERE phone=? AND scene=? ORDER BY id DESC LIMIT 1",
            mapper, phone, scene
        ).firstOrNull()

    fun countSince(phone: String, scene: String, since: Long): Int =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM sms_codes WHERE phone=? AND scene=? AND created_at>=?",
            Int::class.java, phone, scene, since
        ) ?: 0

    fun create(phone: String, scene: String, codeHash: String, expiresAt: Long, now: Long): Long {
        val kh = GeneratedKeyHolder()
        jdbc.update({ conn ->
            conn.prepareStatement(
                "INSERT INTO sms_codes(phone, scene, code_hash, expires_at, attempts, created_at, updated_at) VALUES (?,?,?,?,0,?,?)",
                PreparedStatement.RETURN_GENERATED_KEYS
            ).apply {
                setString(1, phone); setString(2, scene); setString(3, codeHash)
                setLong(4, expiresAt); setLong(5, now); setLong(6, now)
            }
        }, kh)
        return kh.key?.toLong() ?: throw IllegalStateException("创建验证码失败")
    }

    fun markConsumed(id: Long, now: Long) {
        jdbc.update("UPDATE sms_codes SET consumed_at=?, updated_at=? WHERE id=?", now, now, id)
    }

    fun incrementAttempts(id: Long, now: Long) {
        jdbc.update("UPDATE sms_codes SET attempts=attempts+1, updated_at=? WHERE id=?", now, id)
    }

    /** 新验证码生成成功后作废同手机号同场景的其它未使用验证码。 */
    fun invalidatePending(phone: String, scene: String, exceptId: Long, now: Long) {
        jdbc.update(
            "UPDATE sms_codes SET consumed_at=?, updated_at=? WHERE phone=? AND scene=? AND consumed_at IS NULL AND id<>?",
            now, now, phone, scene, exceptId
        )
    }

    fun deleteExpired(before: Long) {
        jdbc.update("DELETE FROM sms_codes WHERE created_at<?", before)
    }
}
