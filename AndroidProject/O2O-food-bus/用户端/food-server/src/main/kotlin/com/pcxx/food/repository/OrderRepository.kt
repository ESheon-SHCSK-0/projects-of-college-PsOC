package com.pcxx.food.repository

import com.pcxx.food.infra.DbHelper

import com.pcxx.food.domain.Order
import com.pcxx.food.domain.OrderItem
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class OrderRepository(private val jdbc: JdbcTemplate) {

    private val orderMapper = { rs: java.sql.ResultSet, _: Int ->
        Order(
            id = rs.getLong("id"),
            orderNo = rs.getString("order_no"),
            userId = rs.getLong("user_id"),
            storeId = rs.getLong("store_id"),
            storeName = rs.getString("store_name"),
            totalAmount = rs.getDouble("total_amount"),
            totalQuantity = rs.getInt("total_quantity"),
            status = rs.getString("status"),
            paymentMethod = rs.getString("payment_method"),
            payAmount = rs.getDoubleOrNull("pay_amount"),
            createdAt = rs.getLong("created_at"),
            paidAt = rs.getLongOrNull("paid_at"),
            expireAt = rs.getLongOrNull("expire_at"),
            couponId = rs.getLongOrNull("coupon_id"),
            couponTitle = rs.getString("coupon_title"),
            couponAmount = rs.getDoubleOrNull("coupon_amount"),
            couponThreshold = rs.getDoubleOrNull("coupon_threshold"),
            discountAmount = rs.getDouble("discount_amount"),
            deletedAt = rs.getLongOrNull("deleted_at")
        )
    }

    private fun java.sql.ResultSet.getDoubleOrNull(col: String): Double? {
        val v = getObject(col) ?: return null
        return (v as Number).toDouble()
    }

    private fun java.sql.ResultSet.getLongOrNull(col: String): Long? {
        val v = getObject(col) ?: return null
        return (v as Number).toLong()
    }

    private fun withItems(order: Order) = order.copy(items = findItems(order.id))

    /** 默认不返回已软删除订单；回收站场景显式传 includeDeleted=true。 */
    fun findById(id: Long, userId: Long? = null, includeDeleted: Boolean = false): Order? {
        val conditions = mutableListOf("id=?")
        val args = mutableListOf<Any?>(id)
        if (userId != null) {
            conditions += "user_id=?"
            args += userId
        }
        if (!includeDeleted) conditions += "deleted_at IS NULL"
        val sql = "SELECT * FROM orders WHERE ${conditions.joinToString(" AND ")}"
        val order = jdbc.query(sql, orderMapper, *args.toTypedArray()).firstOrNull() ?: return null
        return withItems(order)
    }

    fun findByUser(userId: Long): List<Order> =
        jdbc.query(
            "SELECT * FROM orders WHERE user_id=? AND deleted_at IS NULL ORDER BY created_at DESC, id DESC",
            orderMapper, userId
        ).map { withItems(it) }

    /** 回收站订单：仅保留 15 天内的软删除记录。 */
    fun findDeletedByUser(userId: Long, cutoff: Long): List<Order> =
        jdbc.query(
            """SELECT * FROM orders WHERE user_id=? AND deleted_at IS NOT NULL AND deleted_at>=?
               ORDER BY deleted_at DESC, id DESC""",
            orderMapper, userId, cutoff
        ).map { withItems(it) }

    fun findItems(orderId: Long): List<OrderItem> = jdbc.query(
        "SELECT * FROM order_items WHERE order_id=? ORDER BY id",
        { rs, _ -> OrderItem(
            rs.getLong("id"), rs.getLong("order_id"), rs.getLong("product_id"),
            rs.getString("name"), rs.getString("image_url"), rs.getDouble("price"),
            rs.getInt("quantity"), rs.getDouble("subtotal")
        ) }, orderId
    )

    /** 创建订单及其明细；调用方需保证处于事务上下文。 */
    fun create(
        orderNo: String, userId: Long, storeId: Long, storeName: String,
        totalAmount: Double, payAmount: Double, totalQuantity: Int, status: String,
        couponId: Long?, couponTitle: String?, couponAmount: Double?,
        couponThreshold: Double?, discountAmount: Double,
        expireAt: Long, items: List<OrderItemInput>
    ): Long {
        val now = System.currentTimeMillis()
        jdbc.update(
            """INSERT INTO orders(order_no, user_id, store_id, store_name, total_amount, pay_amount,
                total_quantity, status, coupon_id, coupon_title, coupon_amount, coupon_threshold,
                discount_amount, created_at, expire_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
            *arrayOf<Any?>(
                orderNo, userId, storeId, storeName, totalAmount, payAmount, totalQuantity, status,
                couponId, couponTitle, couponAmount, couponThreshold, discountAmount, now, expireAt
            )
        )
        val orderId = DbHelper.lastInsertId(jdbc)
        for (item in items) {
            jdbc.update(
                """INSERT INTO order_items(order_id, product_id, name, image_url, price, quantity, subtotal)
                   VALUES (?,?,?,?,?,?,?)""",
                orderId, item.productId, item.name, item.imageUrl, item.price, item.quantity, item.subtotal
            )
        }
        return orderId
    }

    fun markPaid(orderId: Long, method: String, amount: Double) {
        jdbc.update(
            "UPDATE orders SET status='paid', payment_method=?, pay_amount=?, paid_at=? WHERE id=?",
            method, amount, System.currentTimeMillis(), orderId
        )
    }

    fun markExpired(orderId: Long) {
        jdbc.update("UPDATE orders SET status='unfinished', expire_at=NULL WHERE id=?", orderId)
    }

    fun cancelUnpaid(orderId: Long, userId: Long): Boolean =
        jdbc.update(
            "UPDATE orders SET status='unfinished', expire_at=NULL WHERE id=? AND user_id=? AND status='pending_payment' AND deleted_at IS NULL",
            orderId, userId
        ) > 0

    fun softDelete(orderId: Long, userId: Long, now: Long): Boolean =
        jdbc.update(
            """UPDATE orders SET deleted_at=? WHERE id=? AND user_id=? AND deleted_at IS NULL
               AND status IN ('paid','unfinished','cancelled')""",
            now, orderId, userId
        ) > 0

    fun restore(orderId: Long, userId: Long): Boolean =
        jdbc.update(
            "UPDATE orders SET deleted_at=NULL WHERE id=? AND user_id=? AND deleted_at IS NOT NULL",
            orderId, userId
        ) > 0

    fun permanentDelete(orderId: Long, userId: Long) {
        jdbc.update(
            "DELETE FROM order_items WHERE order_id=? AND order_id IN (SELECT id FROM orders WHERE user_id=?)",
            orderId, userId
        )
        jdbc.update("DELETE FROM orders WHERE id=? AND user_id=?", orderId, userId)
    }

    /** 清理超过保留期的软删除订单。 */
    fun purgeExpired(cutoff: Long) {
        jdbc.update(
            "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE deleted_at IS NOT NULL AND deleted_at<?)",
            cutoff
        )
        jdbc.update("DELETE FROM orders WHERE deleted_at IS NOT NULL AND deleted_at<?", cutoff)
    }

    fun orderNoExists(orderNo: String): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE order_no=?", Int::class.java, orderNo) ?: 0) > 0

    data class OrderItemInput(
        val productId: Long, val name: String, val imageUrl: String?,
        val price: Double, val quantity: Int, val subtotal: Double
    )
}
