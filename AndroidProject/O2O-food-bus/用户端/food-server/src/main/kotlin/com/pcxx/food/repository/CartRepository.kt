package com.pcxx.food.repository

import com.pcxx.food.domain.CartItem
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class CartRepository(private val jdbc: JdbcTemplate) {

    fun findItems(userId: Long): List<CartItem> = jdbc.query(
        "SELECT * FROM cart_items WHERE user_id=? ORDER BY id",
        { rs, _ -> CartItem(
            rs.getLong("id"), rs.getLong("user_id"), rs.getLong("product_id"),
            rs.getInt("quantity"), null
        ) }, userId
    )

    fun findItem(userId: Long, productId: Long): CartItem? = jdbc.query(
        "SELECT * FROM cart_items WHERE user_id=? AND product_id=?",
        { rs, _ -> CartItem(
            rs.getLong("id"), rs.getLong("user_id"), rs.getLong("product_id"),
            rs.getInt("quantity"), null
        ) }, userId, productId
    ).firstOrNull()

    fun addOrIncrease(userId: Long, productId: Long, quantity: Int) {
        val now = System.currentTimeMillis()
        val existing = findItem(userId, productId)
        if (existing == null) {
            jdbc.update(
                "INSERT INTO cart_items(user_id, product_id, quantity, created_at, updated_at) VALUES (?,?,?,?,?)",
                userId, productId, quantity, now, now
            )
        } else {
            jdbc.update(
                "UPDATE cart_items SET quantity=?, updated_at=? WHERE user_id=? AND product_id=?",
                existing.quantity + quantity, now, userId, productId
            )
        }
    }

    fun setQuantity(userId: Long, productId: Long, quantity: Int) {
        jdbc.update(
            "UPDATE cart_items SET quantity=?, updated_at=? WHERE user_id=? AND product_id=?",
            quantity, System.currentTimeMillis(), userId, productId
        )
    }

    fun remove(userId: Long, productId: Long) {
        jdbc.update("DELETE FROM cart_items WHERE user_id=? AND product_id=?", userId, productId)
    }

    fun clear(userId: Long) {
        jdbc.update("DELETE FROM cart_items WHERE user_id=?", userId)
    }
}
