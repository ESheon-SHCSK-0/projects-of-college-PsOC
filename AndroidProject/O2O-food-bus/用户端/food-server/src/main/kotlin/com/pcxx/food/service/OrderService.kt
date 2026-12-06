package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.config.AppProperties
import com.pcxx.food.domain.*
import com.pcxx.food.repository.CartRepository
import com.pcxx.food.repository.CatalogRepository
import com.pcxx.food.repository.CouponRepository
import com.pcxx.food.repository.OrderRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID
import kotlin.math.round

@Service
class OrderService(
    private val orders: OrderRepository,
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
    private val coupons: CouponRepository,
    private val props: AppProperties
) {

    companion object {
        const val RECYCLE_DAYS = 15
        private const val DAY_MS = 24L * 60 * 60 * 1000
    }

    fun listOrders(userId: Long): List<OrderVo> {
        purgeExpired()
        return orders.findByUser(userId).map { reconcile(it).toVo() }
    }

    fun recycleBin(userId: Long): List<OrderVo> {
        purgeExpired()
        return orders.findDeletedByUser(userId, System.currentTimeMillis() - RECYCLE_DAYS * DAY_MS)
            .map { reconcile(it).toVo() }
    }

    fun getOrder(userId: Long, orderId: Long): OrderVo {
        val order = orders.findById(orderId, userId) ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        return reconcile(order).toVo()
    }

    @Transactional
    fun createOrder(userId: Long, req: CreateOrderRequest): OrderVo {
        if (!catalog.storeExists(req.storeId)) throw AppException(ErrorCode.NOT_FOUND, "门店不存在")
        val cartItems = cart.findItems(userId)
        if (cartItems.isEmpty()) throw AppException(ErrorCode.BAD_REQUEST, "购物车为空，请先添加商品")
        val products = catalog.findProductsByIds(cartItems.map { it.productId })
        // 仅使用该门店的商品下单
        val valid = cartItems.filter { products[it.productId]?.storeId == req.storeId }
        if (valid.isEmpty()) throw AppException(ErrorCode.BAD_REQUEST, "购物车中没有该门店的商品")
        val store = catalog.findStore(req.storeId) ?: throw AppException(ErrorCode.NOT_FOUND, "门店不存在")

        val orderItems = valid.mapNotNull { item ->
            products[item.productId]?.let { p ->
                OrderRepository.OrderItemInput(
                    productId = p.id, name = p.name, imageUrl = p.imageUrl,
                    price = p.price, quantity = item.quantity,
                    subtotal = round(p.price * item.quantity * 100) / 100
                )
            }
        }
        val totalAmount = round(orderItems.sumOf { it.subtotal } * 100) / 100
        val totalQty = orderItems.sumOf { it.quantity }
        val orderNo = generateOrderNo()
        val expireAt = System.currentTimeMillis() + props.order.payTimeoutMinutes * 60_000

        // 优惠券校验与折扣计算（快照写入订单，后续券状态变化不影响订单详情）
        val coupon = req.couponId?.let { id ->
            coupons.findUsable(userId, id, System.currentTimeMillis())
                ?: throw AppException(ErrorCode.BAD_REQUEST, "优惠券不可用或已过期")
        }
        if (coupon != null && totalAmount < coupon.threshold) {
            throw AppException(ErrorCode.BAD_REQUEST, "订单金额未达到优惠券使用门槛")
        }
        val discount = if (coupon == null) 0.0 else round(minOf(coupon.amount, totalAmount) * 100) / 100
        val payAmount = round((totalAmount - discount) * 100) / 100

        val orderId = orders.create(
            orderNo = orderNo, userId = userId, storeId = req.storeId, storeName = store.name,
            totalAmount = totalAmount, payAmount = payAmount, totalQuantity = totalQty, status = "pending_payment",
            couponId = coupon?.id, couponTitle = coupon?.title, couponAmount = coupon?.amount,
            couponThreshold = coupon?.threshold, discountAmount = discount,
            expireAt = expireAt, items = orderItems
        )
        if (coupon != null && !coupons.markUsed(coupon.id)) {
            throw AppException(ErrorCode.CONFLICT, "优惠券已被使用，请重新下单")
        }
        // 下单成功后，从购物车移除已下单商品
        valid.forEach { cart.remove(userId, it.productId) }
        return getOrder(userId, orderId)
    }

    @Transactional
    fun pay(userId: Long, orderId: Long, req: PayRequest): PayResultVo {
        val order = orders.findById(orderId, userId) ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        reconcile(order)
        val fresh = orders.findById(orderId, userId) ?: throw AppException(ErrorCode.NOT_FOUND)
        if (fresh.status != "pending_payment") throw AppException(ErrorCode.ORDER_NOT_PAYABLE, "订单已支付或已取消")
        if (fresh.expireAt != null && fresh.expireAt!! < System.currentTimeMillis()) {
            throw AppException(ErrorCode.ORDER_NOT_PAYABLE, "订单已超时，请重新下单")
        }
        val amount = fresh.payAmount ?: fresh.totalAmount
        orders.markPaid(orderId, req.paymentMethod, amount)
        val paid = orders.findById(orderId, userId)!!
        return PayResultVo(
            orderId = paid.id, orderNo = paid.orderNo, status = paid.status,
            paymentMethod = paid.paymentMethod!!, payAmount = paid.payAmount!!, paidAt = paid.paidAt!!
        )
    }

    /** 取消未支付订单：状态由待支付改为未完成，之后才允许删除。 */
    @Transactional
    fun cancel(userId: Long, orderId: Long): OrderVo {
        val order = orders.findById(orderId, userId) ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        reconcile(order)
        if (order.status != "pending_payment") {
            throw AppException(ErrorCode.BAD_REQUEST, "只有待支付订单可以取消")
        }
        if (!orders.cancelUnpaid(orderId, userId)) {
            throw AppException(ErrorCode.CONFLICT, "订单状态已变化，请刷新后重试")
        }
        return getOrder(userId, orderId)
    }

    /** 软删除：订单进入回收站，15 天后自动彻底清除。 */
    @Transactional
    fun softDelete(userId: Long, orderId: Long) {
        val order = orders.findById(orderId, userId) ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        assertDeletable(order)
        if (!orders.softDelete(orderId, userId, System.currentTimeMillis())) {
            throw AppException(ErrorCode.CONFLICT, "订单已删除或状态已变化")
        }
    }

    @Transactional
    fun batchSoftDelete(userId: Long, req: BatchDeleteRequest): BatchDeleteVo {
        val now = System.currentTimeMillis()
        var deleted = 0
        var skipped = 0
        req.ids.distinct().forEach { id ->
            val order = orders.findById(id, userId)
            if (order == null || order.status == "pending_payment") {
                skipped++
            } else if (orders.softDelete(id, userId, now)) {
                deleted++
            } else {
                skipped++
            }
        }
        return BatchDeleteVo(deleted, skipped)
    }

    @Transactional
    fun restore(userId: Long, orderId: Long): OrderVo {
        val order = orders.findById(orderId, userId, includeDeleted = true)
            ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        val deletedAt = order.deletedAt ?: throw AppException(ErrorCode.BAD_REQUEST, "订单不在回收站")
        if (deletedAt < System.currentTimeMillis() - RECYCLE_DAYS * DAY_MS) {
            throw AppException(ErrorCode.BAD_REQUEST, "订单已超过回收站保留期")
        }
        if (!orders.restore(orderId, userId)) {
            throw AppException(ErrorCode.CONFLICT, "恢复失败，请刷新后重试")
        }
        return getOrder(userId, orderId)
    }

    @Transactional
    fun permanentDelete(userId: Long, orderId: Long) {
        val order = orders.findById(orderId, userId, includeDeleted = true)
            ?: throw AppException(ErrorCode.NOT_FOUND, "订单不存在")
        if (order.deletedAt == null) throw AppException(ErrorCode.BAD_REQUEST, "订单不在回收站")
        orders.permanentDelete(orderId, userId)
    }

    private fun assertDeletable(order: Order) {
        if (order.status == "pending_payment") {
            throw AppException(ErrorCode.BAD_REQUEST, "待支付订单需先取消后才能删除")
        }
    }

    private fun purgeExpired() {
        orders.purgeExpired(System.currentTimeMillis() - RECYCLE_DAYS * DAY_MS)
    }

    /** 将超时未支付的订单置为未完成。 */
    private fun reconcile(order: Order): Order {
        if (order.status == "pending_payment" && order.expireAt != null && order.expireAt!! < System.currentTimeMillis()) {
            orders.markExpired(order.id)
            return order.copy(status = "unfinished", expireAt = null)
        }
        return order
    }

    private fun generateOrderNo(): String {
        for (i in 0..5) {
            val no = "FD${Instant.now().epochSecond}${String.format("%04d", (Math.random() * 10000).toInt())}"
            if (!orders.orderNoExists(no)) return no
        }
        return "FD${System.currentTimeMillis()}${UUID.randomUUID().toString().substring(0, 4).uppercase()}"
    }

    private fun Order.toVo(): OrderVo {
        val remaining = if (status == "pending_payment" && expireAt != null) {
            maxOf(0, (expireAt!! - System.currentTimeMillis()) / 1000)
        } else 0
        val remainingDays = if (deletedAt != null) {
            maxOf(0, RECYCLE_DAYS - ((System.currentTimeMillis() - deletedAt!!) / DAY_MS).toInt())
        } else 0
        return OrderVo(
            id = id, orderNo = orderNo, storeId = storeId, storeName = storeName,
            totalAmount = totalAmount, totalQuantity = totalQuantity, status = status,
            paymentMethod = paymentMethod, payAmount = payAmount, createdAt = createdAt,
            paidAt = paidAt, expireAt = expireAt, remainingSeconds = remaining,
            couponId = couponId, couponTitle = couponTitle, couponAmount = couponAmount,
            couponThreshold = couponThreshold, discountAmount = discountAmount,
            deletedAt = deletedAt, recycleRemainingDays = remainingDays,
            items = items.map {
                OrderItemVo(
                    productId = it.productId, name = it.name, imageUrl = it.imageUrl,
                    price = it.price, quantity = it.quantity, subtotal = it.subtotal
                )
            }
        )
    }
}
