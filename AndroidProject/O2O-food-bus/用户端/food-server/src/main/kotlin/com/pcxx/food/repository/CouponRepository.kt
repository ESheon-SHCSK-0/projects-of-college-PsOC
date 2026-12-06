package com.pcxx.food.repository

import com.pcxx.food.infra.DbHelper

import com.pcxx.food.domain.Coupon
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Repository
class CouponRepository(private val jdbc: JdbcTemplate) {

    private val mapper = RowMapper { rs, _ ->
        Coupon(
            id = rs.getLong("id"),
            userId = rs.getLong("user_id"),
            amount = rs.getDouble("amount"),
            threshold = rs.getDouble("threshold"),
            title = rs.getString("title"),
            expireAt = rs.getLong("expire_at"),
            used = rs.getInt("used") == 1,
            createdAt = rs.getLong("created_at")
        )
    }

    fun listByUser(userId: Long): List<Coupon> =
        jdbc.query(
            "SELECT * FROM coupons WHERE user_id = ? ORDER BY used ASC, expire_at ASC, id DESC",
            mapper, userId
        )

    /** 找出当前用户可用（未使用、未过期）的指定优惠券。 */
    fun findUsable(userId: Long, couponId: Long, now: Long): Coupon? =
        jdbc.query(
            "SELECT * FROM coupons WHERE id=? AND user_id=? AND used=0 AND expire_at>?",
            mapper, couponId, userId, now
        ).firstOrNull()

    /** 原子标记已使用，返回是否成功（防止并发重复使用）。 */
    fun markUsed(couponId: Long): Boolean =
        jdbc.update("UPDATE coupons SET used=1 WHERE id=? AND used=0", couponId) > 0

    fun create(userId: Long, amount: Double, threshold: Double, title: String, expireAt: Long, now: Long): Coupon {
        jdbc.update(
            "INSERT INTO coupons(user_id, amount, threshold, title, expire_at, used, created_at) VALUES (?,?,?,?,?,0,?)",
            userId, amount, threshold, title, expireAt, now
        )
        val id = DbHelper.lastInsertId(jdbc)
        return jdbc.query("SELECT * FROM coupons WHERE id = ?", mapper, id).first()
    }

    /** 今日已抽次数（按服务端日期统计，防客户端篡改） */
    fun todayCount(userId: Long): Int =
        jdbc.queryForObject(
            "SELECT COALESCE(SUM(count), 0) FROM coupon_draws WHERE user_id = ? AND draw_date = ?",
            Int::class.java, userId, LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        ) ?: 0

    fun recordDraw(userId: Long) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val sql = if (com.pcxx.food.infra.DbHelper.isMySql()) {
            "INSERT INTO coupon_draws(user_id, draw_date, count) VALUES (?,?,1) ON DUPLICATE KEY UPDATE count = count + 1"
        } else {
            """INSERT INTO coupon_draws(user_id, draw_date, count) VALUES (?,?,1)
               ON CONFLICT(user_id, draw_date) DO UPDATE SET count = count + 1"""
        }
        jdbc.update(sql, userId, today)
    }
}
