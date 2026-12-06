package com.pcxx.food.repository

import com.pcxx.food.infra.DbHelper

import com.pcxx.food.domain.Address
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

@Repository
class AddressRepository(private val jdbc: JdbcTemplate) {

    private val mapper = RowMapper { rs, _ ->
        Address(
            id = rs.getLong("id"),
            userId = rs.getLong("user_id"),
            receiverName = rs.getString("receiver_name"),
            phone = rs.getString("phone"),
            detailAddress = rs.getString("detail_address"),
            region = rs.getString("region"),
            isDefault = rs.getInt("is_default") == 1,
            createdAt = rs.getLong("created_at"),
            updatedAt = rs.getLong("updated_at")
        )
    }

    fun listByUser(userId: Long): List<Address> =
        jdbc.query(
            "SELECT * FROM addresses WHERE user_id = ? ORDER BY is_default DESC, id DESC",
            mapper, userId
        )

    fun findById(userId: Long, id: Long): Address? =
        jdbc.query("SELECT * FROM addresses WHERE id = ? AND user_id = ?", mapper, id, userId).firstOrNull()

    fun countByUser(userId: Long): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM addresses WHERE user_id = ?", Int::class.java, userId) ?: 0

    fun create(userId: Long, receiverName: String, phone: String, detailAddress: String,
               region: String?, isDefault: Boolean): Address {
        val now = System.currentTimeMillis()
        val shouldBeDefault = isDefault || countByUser(userId) == 0
        if (shouldBeDefault) clearDefault(userId)
        jdbc.update(
            """INSERT INTO addresses(user_id, receiver_name, phone, detail_address, region, is_default, created_at, updated_at)
               VALUES (?,?,?,?,?,?,?,?)""",
            userId, receiverName, phone, detailAddress, region, if (shouldBeDefault) 1 else 0, now, now
        )
        val id = DbHelper.lastInsertId(jdbc)
        return findById(userId, id)!!
    }

    fun update(userId: Long, id: Long, receiverName: String, phone: String, detailAddress: String,
               region: String?, isDefault: Boolean): Address {
        val now = System.currentTimeMillis()
        if (isDefault) clearDefault(userId)
        jdbc.update(
            """UPDATE addresses SET receiver_name=?, phone=?, detail_address=?, region=?, is_default=?, updated_at=?
               WHERE id=? AND user_id=?""",
            receiverName, phone, detailAddress, region, if (isDefault) 1 else 0, now, id, userId
        )
        return findById(userId, id)!!
    }

    fun setDefault(userId: Long, id: Long) {
        clearDefault(userId)
        jdbc.update("UPDATE addresses SET is_default=1, updated_at=? WHERE id=? AND user_id=?", System.currentTimeMillis(), id, userId)
    }

    fun delete(userId: Long, id: Long) {
        val wasDefault = findById(userId, id)?.isDefault == true
        jdbc.update("DELETE FROM addresses WHERE id=? AND user_id=?", id, userId)
        // 删除默认地址后，若还有其它地址，自动将最早的一个设为默认
        if (wasDefault) {
            val first = jdbc.query(
                "SELECT id FROM addresses WHERE user_id = ? ORDER BY id ASC LIMIT 1",
                { rs, _ -> rs.getLong("id") }, userId
            ).firstOrNull()
            if (first != null) jdbc.update("UPDATE addresses SET is_default=1 WHERE id=?", first)
        }
    }

    private fun clearDefault(userId: Long) {
        jdbc.update("UPDATE addresses SET is_default=0 WHERE user_id=? AND is_default=1", userId)
    }
}
