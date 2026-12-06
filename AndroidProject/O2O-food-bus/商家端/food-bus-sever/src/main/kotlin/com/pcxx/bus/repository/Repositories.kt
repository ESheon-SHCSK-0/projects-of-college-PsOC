package com.pcxx.bus.repository

import com.pcxx.bus.domain.CategoryVo
import com.pcxx.bus.domain.Merchant
import com.pcxx.bus.domain.MerchantOrderItemVo
import com.pcxx.bus.domain.MerchantOrderVo
import com.pcxx.bus.domain.ProductVo
import com.pcxx.bus.domain.StoreVo
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.PreparedStatement
import java.sql.ResultSet

private fun nullableLong(rs: ResultSet, col: String): Long? {
    val v = rs.getLong(col)
    return if (rs.wasNull()) null else v
}

private fun nullableDouble(rs: ResultSet, col: String): Double? {
    val v = rs.getDouble(col)
    return if (rs.wasNull()) null else v
}

@Repository
class MerchantRepository(private val jdbc: JdbcTemplate) {

    fun findByUsername(username: String): Merchant? = jdbc.query(
        "SELECT * FROM merchants WHERE username=?",
        { rs, _ -> Merchant(
            rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
            rs.getString("nickname"), rs.getString("phone"),
            rs.getLong("created_at"), rs.getLong("updated_at")
        ) }, username
    ).firstOrNull()

    fun findByPhone(phone: String): Merchant? = jdbc.query(
        "SELECT * FROM merchants WHERE phone=? LIMIT 1",
        { rs, _ -> Merchant(
            rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
            rs.getString("nickname"), rs.getString("phone"),
            rs.getLong("created_at"), rs.getLong("updated_at")
        ) }, phone
    ).firstOrNull()

    fun existsByPhone(phone: String): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM merchants WHERE phone=?", Int::class.java, phone) ?: 0) > 0

    fun updatePhone(id: Long, phone: String) {
        jdbc.update("UPDATE merchants SET phone=?, updated_at=? WHERE id=?", phone, System.currentTimeMillis(), id)
    }

    fun findById(id: Long): Merchant? = jdbc.query(
        "SELECT * FROM merchants WHERE id=?",
        { rs, _ -> Merchant(
            rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
            rs.getString("nickname"), rs.getString("phone"),
            rs.getLong("created_at"), rs.getLong("updated_at")
        ) }, id
    ).firstOrNull()

    fun existsByUsername(username: String): Boolean =
        (jdbc.queryForObject("SELECT COUNT(*) FROM merchants WHERE username=?", Int::class.java, username) ?: 0) > 0

    fun create(username: String, hash: String, nickname: String?, phone: String?, now: Long): Long {
        val kh = GeneratedKeyHolder()
        jdbc.update({ conn ->
            conn.prepareStatement(
                "INSERT INTO merchants(username,password_hash,nickname,phone,created_at,updated_at) VALUES (?,?,?,?,?,?)",
                PreparedStatement.RETURN_GENERATED_KEYS
            ).apply {
                setString(1, username); setString(2, hash)
                setString(3, nickname); setString(4, phone)
                setLong(5, now); setLong(6, now)
            }
        }, kh)
        return kh.key?.toLong() ?: throw IllegalStateException("创建商户失败")
    }

    /**
     * 物理清除商家账号及其店铺下的商品/分类/相册/购物车数据。
     * 店铺仅做软删除，以保留 orders.store_id → stores(id) 的历史订单外键完整性。
     */
    fun deleteAccountCascade(merchantId: Long) {
        val now = System.currentTimeMillis()
        // 包含已软删除店铺，确保注销时该类店铺下的残留数据也被清理
        val storeIds = jdbc.query(
            "SELECT id FROM stores WHERE owner_id=?",
            { rs, _ -> rs.getLong("id") }, merchantId
        )
        if (storeIds.isNotEmpty()) {
            val placeholders = storeIds.joinToString(",") { "?" }
            val args = storeIds.map { it as Any? }.toTypedArray()
            jdbc.update(
                "DELETE FROM cart_items WHERE product_id IN (SELECT id FROM products WHERE store_id IN ($placeholders))",
                *args
            )
            jdbc.update("DELETE FROM store_images WHERE store_id IN ($placeholders)", *args)
            jdbc.update("DELETE FROM products WHERE store_id IN ($placeholders)", *args)
            jdbc.update("DELETE FROM categories WHERE store_id IN ($placeholders)", *args)
        }
        jdbc.update("UPDATE stores SET deleted_at=? WHERE owner_id=? AND deleted_at IS NULL", now, merchantId)
        jdbc.update("DELETE FROM merchants WHERE id=?", merchantId)
    }
}

@Repository
class StoreRepository(private val jdbc: JdbcTemplate) {

    private val mapper = { rs: ResultSet, _: Int ->
        val id = rs.getLong("id")
        StoreVo(
            id = id,
            name = rs.getString("name"),
            imageUrl = rs.getString("image_url"),
            distanceKm = nullableDouble(rs, "distance_km") ?: 0.0,
            openStatus = rs.getString("open_status"),
            description = rs.getString("description"),
            address = rs.getString("address"),
            contactPhone = rs.getString("contact_phone"),
            businessHours = rs.getString("business_hours"),
            logoUrl = rs.getString("logo_url"),
            addressImageUrl = rs.getString("address_image_url"),
            manager = rs.getString("manager"),
            licenseNo = rs.getString("license_no"),
            region = rs.getString("region"),
            auditStatus = rs.getString("audit_status"),
            auditRemark = rs.getString("audit_remark"),
            createdAt = nullableLong(rs, "created_at"),
            productCount = 0,
            audit = com.pcxx.bus.domain.AuditVo(
                status = rs.getString("audit_status"),
                certified = rs.getString("audit_status") == "approved"
            )
        )
    }

    /** 商品数量单独查询，避免在 RowMapper 内再次取 JDBC 连接（连接池大小为 1）。 */
    private fun productCounts(): Map<Long, Int> = jdbc.query(
        "SELECT store_id, COUNT(*) AS c FROM products GROUP BY store_id"
    ) { rs, _ -> rs.getLong("store_id") to rs.getInt("c") }.toMap()

    private fun imagesByStores(): Map<Long, List<String>> = jdbc.query(
        "SELECT store_id, url FROM store_images ORDER BY store_id, sort_order, id"
    ) { rs, _ -> rs.getLong("store_id") to rs.getString("url") }
        .groupBy({ it.first }, { it.second })

    fun images(storeId: Long): List<String> = jdbc.query(
        "SELECT url FROM store_images WHERE store_id=? ORDER BY sort_order, id",
        { rs, _ -> rs.getString("url") }, storeId
    )

    fun replaceImages(storeId: Long, urls: List<String>, now: Long) {
        jdbc.update("DELETE FROM store_images WHERE store_id=?", storeId)
        urls.forEachIndexed { index, url ->
            jdbc.update(
                "INSERT INTO store_images(store_id,url,sort_order,created_at) VALUES (?,?,?,?)",
                storeId, url, index, now
            )
        }
    }

    fun findByOwner(ownerId: Long): List<StoreVo> {
        val counts = productCounts()
        val images = imagesByStores()
        return jdbc.query(
            "SELECT * FROM stores WHERE owner_id=? AND deleted_at IS NULL ORDER BY id DESC", mapper, ownerId
        ).map { it.copy(productCount = counts[it.id] ?: 0, images = images[it.id] ?: emptyList()) }
    }

    fun findOwned(ownerId: Long, storeId: Long): StoreVo? {
        val count = jdbc.queryForObject("SELECT COUNT(*) FROM products WHERE store_id=?", Int::class.java, storeId) ?: 0
        val images = images(storeId)
        return jdbc.query(
            "SELECT * FROM stores WHERE id=? AND owner_id=? AND deleted_at IS NULL", mapper, storeId, ownerId
        ).firstOrNull()?.copy(productCount = count, images = images)
    }

    fun create(ownerId: Long, req: com.pcxx.bus.domain.StoreRequest, now: Long): Long {
        val kh = GeneratedKeyHolder()
        // 相册首图同时作为店铺头像（image_url / logo_url），兼容旧版点餐端展示逻辑
        val images = req.images.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
        val firstImage = images.firstOrNull()
        jdbc.update({ conn ->
            conn.prepareStatement(
                """INSERT INTO stores(name,image_url,distance_km,open_status,description,sort_order,
                   owner_id,audit_status,contact_phone,address,business_hours,created_at,updated_at,
                   logo_url,address_image_url,manager,license_no,region)
                   VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
                PreparedStatement.RETURN_GENERATED_KEYS
            ).apply {
                setString(1, req.name.trim()); setString(2, firstImage ?: req.imageUrl); setDouble(3, 0.0)
                setString(4, "open"); setString(5, req.description); setInt(6, 0)
                setLong(7, ownerId); setString(8, "pending")
                setString(9, req.contactPhone); setString(10, req.address); setString(11, req.businessHours)
                setLong(12, now); setLong(13, now)
                setString(14, firstImage ?: req.logoUrl); setString(15, req.addressImageUrl)
                setString(16, req.manager.trim()); setString(17, req.licenseNo); setString(18, req.region)
            }
        }, kh)
        val id = kh.key?.toLong() ?: throw IllegalStateException("创建店铺失败")
        if (req.images != null) replaceImages(id, images, now)
        return id
    }

    fun update(ownerId: Long, storeId: Long, req: com.pcxx.bus.domain.StoreRequest, now: Long): Boolean {
        val images = req.images.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
        val firstImage = images.firstOrNull()
        val changed = jdbc.update(
            """UPDATE stores SET name=?, description=?, image_url=?, address=?, contact_phone=?,
               business_hours=?, updated_at=?, logo_url=?, address_image_url=?, manager=?, license_no=?, region=?
               WHERE id=? AND owner_id=? AND deleted_at IS NULL""",
            req.name.trim(), req.description, firstImage ?: req.imageUrl, req.address, req.contactPhone,
            req.businessHours, now, firstImage ?: req.logoUrl, req.addressImageUrl, req.manager.trim(), req.licenseNo,
            req.region, storeId, ownerId
        ) > 0
        if (changed && req.images != null) replaceImages(storeId, images, now)
        return changed
    }

    fun updateOpenStatus(ownerId: Long, storeId: Long, openStatus: String, now: Long): Boolean =
        jdbc.update(
            "UPDATE stores SET open_status=?, updated_at=? WHERE id=? AND owner_id=? AND deleted_at IS NULL",
            openStatus, now, storeId, ownerId
        ) > 0

    fun softDelete(ownerId: Long, storeId: Long, now: Long): Boolean =
        jdbc.update(
            "UPDATE stores SET deleted_at=?, updated_at=? WHERE id=? AND owner_id=? AND deleted_at IS NULL",
            now, now, storeId, ownerId
        ) > 0
}

@Repository
class CategoryRepository(private val jdbc: JdbcTemplate) {

    private val mapper = { rs: ResultSet, _: Int ->
        CategoryVo(
            id = rs.getLong("id"),
            name = rs.getString("name"),
            sortOrder = rs.getInt("sort_order")
        )
    }

    /** 商品数单独查询后内存合并，避免在 RowMapper 内再次取连接（连接池大小为 1）。 */
    private fun productCounts(storeId: Long): Map<Long, Int> = jdbc.query(
        "SELECT category_id, COUNT(*) AS c FROM products WHERE store_id=? GROUP BY category_id",
        { rs, _ -> rs.getLong("category_id") to rs.getInt("c") }, storeId
    ).toMap()

    fun listCategories(storeId: Long): List<CategoryVo> {
        val counts = productCounts(storeId)
        return jdbc.query(
            "SELECT id,name,sort_order FROM categories WHERE store_id=? ORDER BY sort_order,id",
            mapper, storeId
        ).map { it.copy(productCount = counts[it.id] ?: 0) }
    }

    fun findCategory(storeId: Long, categoryId: Long): CategoryVo? =
        listCategories(storeId).firstOrNull { it.id == categoryId }

    fun createCategory(storeId: Long, name: String, sortOrder: Int): Long {
        val kh = GeneratedKeyHolder()
        jdbc.update({ conn ->
            conn.prepareStatement(
                "INSERT INTO categories(store_id,name,sort_order) VALUES (?,?,?)",
                PreparedStatement.RETURN_GENERATED_KEYS
            ).apply {
                setLong(1, storeId); setString(2, name); setInt(3, sortOrder)
            }
        }, kh)
        return kh.key?.toLong() ?: throw IllegalStateException("创建分组失败")
    }

    fun updateCategory(storeId: Long, categoryId: Long, name: String, sortOrder: Int): Boolean =
        jdbc.update(
            "UPDATE categories SET name=?, sort_order=? WHERE id=? AND store_id=?",
            name, sortOrder, categoryId, storeId
        ) > 0

    /**
     * 删除分组前先迁移其下商品：优先迁到 sort_order 最小的其它分组；
     * 若该店没有其它分组，则先创建"菜单"分组再迁移。全过程在同一事务内完成。
     */
    @Transactional
    fun deleteCategory(storeId: Long, categoryId: Long) {
        val targetId = jdbc.query(
            "SELECT id FROM categories WHERE store_id=? AND id<>? ORDER BY sort_order,id LIMIT 1",
            { rs, _ -> rs.getLong("id") }, storeId, categoryId
        ).firstOrNull() ?: run {
            jdbc.update("INSERT INTO categories(store_id,name,sort_order) VALUES (?,?,0)", storeId, "菜单")
            jdbc.query(
                "SELECT id FROM categories WHERE store_id=? AND name='菜单' ORDER BY id LIMIT 1",
                { rs, _ -> rs.getLong("id") }, storeId
            ).firstOrNull() ?: throw IllegalStateException("创建默认分组失败")
        }
        jdbc.update(
            "UPDATE products SET category_id=? WHERE store_id=? AND category_id=?",
            targetId, storeId, categoryId
        )
        jdbc.update("DELETE FROM categories WHERE id=? AND store_id=?", categoryId, storeId)
    }

    /** 取该店第一个分组（按 sort_order,id）；没有则创建"菜单"分组并返回其 id。 */
    fun ensureDefaultCategory(storeId: Long): Long {
        val sql = "SELECT id FROM categories WHERE store_id=? ORDER BY sort_order,id LIMIT 1"
        val existing = jdbc.query(sql, { rs, _ -> rs.getLong("id") }, storeId).firstOrNull()
        if (existing != null) return existing
        jdbc.update("INSERT INTO categories(store_id,name,sort_order) VALUES (?,?,0)", storeId, "菜单")
        return jdbc.query(sql, { rs, _ -> rs.getLong("id") }, storeId).firstOrNull()
            ?: throw IllegalStateException("创建默认分组失败")
    }
}

@Repository
class ProductRepository(private val jdbc: JdbcTemplate) {

    private val mapper = { rs: ResultSet, _: Int -> ProductVo(
        rs.getLong("id"), rs.getLong("store_id"), rs.getLong("category_id"),
        rs.getString("name"), rs.getString("description"), rs.getString("image_url"),
        rs.getDouble("price"), rs.getInt("sales"), rs.getDouble("rating"), rs.getInt("sort_order")
    ) }

    fun list(storeId: Long): List<ProductVo> = jdbc.query(
        "SELECT * FROM products WHERE store_id=? ORDER BY sort_order, id", mapper, storeId
    )

    fun findById(id: Long): ProductVo? = jdbc.query(
        "SELECT * FROM products WHERE id=?", mapper, id
    ).firstOrNull()

    fun findOwnedProduct(ownerId: Long, productId: Long): ProductVo? = jdbc.query(
        """SELECT p.* FROM products p JOIN stores s ON s.id=p.store_id
           WHERE p.id=? AND s.owner_id=? AND s.deleted_at IS NULL""", mapper, productId, ownerId
    ).firstOrNull()

    fun create(storeId: Long, categoryId: Long, name: String, description: String?, imageUrl: String?,
               price: Double, sortOrder: Int): Long {
        val kh = GeneratedKeyHolder()
        jdbc.update({ conn ->
            conn.prepareStatement(
                """INSERT INTO products(store_id,category_id,name,description,image_url,price,sales,rating,sort_order)
                   VALUES (?,?,?,?,?,?,0,5.0,?)""",
                PreparedStatement.RETURN_GENERATED_KEYS
            ).apply {
                setLong(1, storeId); setLong(2, categoryId); setString(3, name)
                setString(4, description); setString(5, imageUrl); setDouble(6, price); setInt(7, sortOrder)
            }
        }, kh)
        return kh.key?.toLong() ?: throw IllegalStateException("创建商品失败")
    }

    fun update(id: Long, name: String, description: String?, imageUrl: String?, price: Double, sortOrder: Int,
               categoryId: Long): Boolean =
        jdbc.update(
            "UPDATE products SET name=?, description=?, image_url=?, price=?, sort_order=?, category_id=? WHERE id=?",
            name, description, imageUrl, price, sortOrder, categoryId, id
        ) > 0

    /** 删除商品时先清理购物车引用，避免 SQLite 外键约束阻止删除。 */
    fun delete(id: Long): Boolean {
        val removed = jdbc.update("DELETE FROM cart_items WHERE product_id=?", id)
        log.debug("清理购物车引用 {} 条", removed)
        return jdbc.update("DELETE FROM products WHERE id=?", id) > 0
    }

    companion object {
        private val log = org.slf4j.LoggerFactory.getLogger(ProductRepository::class.java)
    }
}

@Repository
class MerchantOrderRepository(private val jdbc: JdbcTemplate) {

    private fun statusText(status: String?): String = when (status) {
        "pending_payment" -> "待支付"
        "paid" -> "已支付"
        "unfinished" -> "未完成"
        "cancelled" -> "已取消"
        else -> "未知"
    }

    private val orderMapper = { rs: ResultSet, _: Int ->
        MerchantOrderVo(
            id = rs.getLong("id"),
            orderNo = rs.getString("order_no"),
            userId = rs.getLong("user_id"),
            storeId = rs.getLong("store_id"),
            storeName = rs.getString("store_name"),
            totalAmount = rs.getDouble("total_amount"),
            totalQuantity = rs.getInt("total_quantity"),
            status = rs.getString("status"),
            statusText = statusText(rs.getString("status")),
            paymentMethod = rs.getString("payment_method"),
            discountAmount = nullableDouble(rs, "discount_amount") ?: 0.0,
            createdAt = rs.getLong("created_at"),
            paidAt = nullableLong(rs, "paid_at")
        )
    }

    /**
     * 商家名下全部店铺的订单。用 JOIN 限定归属，不约束 stores.deleted_at，
     * 使已软删除店铺的历史订单同样可见；每个订单附带订单项。
     */
    fun listOrders(merchantId: Long): List<MerchantOrderVo> {
        val orders = jdbc.query(
            """SELECT o.* FROM orders o
               JOIN stores s ON s.id = o.store_id
               WHERE s.owner_id=?
               ORDER BY o.created_at DESC, o.id DESC""",
            orderMapper, merchantId
        )
        if (orders.isEmpty()) return emptyList()
        val itemsByOrderId = findItems(orders.map { it.id })
        return orders.map { it.copy(items = itemsByOrderId[it.id] ?: emptyList()) }
    }

    /** 订单项按 order_id 一次性批量取回后分组，避免在 RowMapper 内再次取连接（连接池最大 1）。 */
    private fun findItems(orderIds: List<Long>): Map<Long, List<MerchantOrderItemVo>> {
        if (orderIds.isEmpty()) return emptyMap()
        val placeholders = orderIds.joinToString(",") { "?" }
        val args = orderIds.map { it as Any? }.toTypedArray()
        return jdbc.query(
            "SELECT * FROM order_items WHERE order_id IN ($placeholders) ORDER BY id",
            { rs, _ ->
                rs.getLong("order_id") to MerchantOrderItemVo(
                    id = rs.getLong("id"),
                    productId = rs.getLong("product_id"),
                    name = rs.getString("name"),
                    imageUrl = rs.getString("image_url"),
                    price = rs.getDouble("price"),
                    quantity = rs.getInt("quantity"),
                    subtotal = rs.getDouble("subtotal")
                )
            },
            *args
        ).groupBy({ it.first }, { it.second })
    }
}
