package com.pcxx.food.repository

import com.pcxx.food.domain.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class CatalogRepository(private val jdbc: JdbcTemplate) {

    private val storeMapper = { rs: java.sql.ResultSet, _: Int ->
        Store(
            id = rs.getLong("id"),
            name = rs.getString("name"),
            imageUrl = rs.getString("image_url"),
            distanceKm = rs.getDouble("distance_km"),
            openStatus = rs.getString("open_status"),
            description = rs.getString("description"),
            address = rs.getString("address"),
            contactPhone = rs.getString("contact_phone"),
            businessHours = rs.getString("business_hours"),
            logoUrl = rs.getString("logo_url"),
            addressImageUrl = rs.getString("address_image_url"),
            manager = rs.getString("manager"),
            licenseNo = rs.getString("license_no"),
            region = rs.getString("region")
        )
    }

    private fun imagesByStores(): Map<Long, List<String>> = jdbc.query(
        "SELECT store_id, url FROM store_images ORDER BY store_id, sort_order, id"
    ) { rs, _ -> rs.getLong("store_id") to rs.getString("url") }
        .groupBy({ it.first }, { it.second })

    private fun images(storeId: Long): List<String> = jdbc.query(
        "SELECT url FROM store_images WHERE store_id=? ORDER BY sort_order, id",
        { rs, _ -> rs.getString("url") }, storeId
    )

    fun findAllStores(): List<Store> {
        val images = imagesByStores()
        return jdbc.query(
            "SELECT * FROM stores WHERE deleted_at IS NULL ORDER BY sort_order, id", storeMapper
        ).map { it.copy(images = images[it.id] ?: emptyList()) }
    }

    fun findStore(id: Long): Store? = jdbc.query(
        "SELECT * FROM stores WHERE id=? AND deleted_at IS NULL", storeMapper, id
    ).firstOrNull()?.copy(images = images(id))

    fun findCategories(storeId: Long): List<Category> = jdbc.query(
        "SELECT * FROM categories WHERE store_id=? ORDER BY sort_order, id",
        { rs, _ -> Category(rs.getLong("id"), rs.getLong("store_id"), rs.getString("name"), rs.getInt("sort_order")) },
        storeId
    )

    fun findProducts(storeId: Long): List<Product> = jdbc.query(
        "SELECT * FROM products WHERE store_id=? ORDER BY category_id, sort_order, id",
        { rs, _ -> Product(
            rs.getLong("id"), rs.getLong("store_id"), rs.getLong("category_id"),
            rs.getString("name"), rs.getString("description"), rs.getString("image_url"),
            rs.getDouble("price"), rs.getInt("sales"), rs.getDouble("rating")
        ) }, storeId
    )

    fun findProduct(id: Long): Product? = jdbc.query(
        "SELECT * FROM products WHERE id=?",
        { rs, _ -> Product(
            rs.getLong("id"), rs.getLong("store_id"), rs.getLong("category_id"),
            rs.getString("name"), rs.getString("description"), rs.getString("image_url"),
            rs.getDouble("price"), rs.getInt("sales"), rs.getDouble("rating")
        ) }, id
    ).firstOrNull()

    fun findProductsByIds(ids: List<Long>): Map<Long, Product> {
        if (ids.isEmpty()) return emptyMap()
        val placeholders = ids.joinToString(",") { "?" }
        return jdbc.query(
            "SELECT * FROM products WHERE id IN ($placeholders)",
            { rs, _ ->
                rs.getLong("id") to Product(
                    rs.getLong("id"), rs.getLong("store_id"), rs.getLong("category_id"),
                    rs.getString("name"), rs.getString("description"), rs.getString("image_url"),
                    rs.getDouble("price"), rs.getInt("sales"), rs.getDouble("rating")
                )
            }, *ids.toTypedArray()
        ).toMap()
    }

    fun storeExists(storeId: Long): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM stores WHERE id=?", Int::class.java, storeId) ?: 0) > 0
}
