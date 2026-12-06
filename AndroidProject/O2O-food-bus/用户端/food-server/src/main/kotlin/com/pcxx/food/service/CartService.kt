package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.domain.*
import com.pcxx.food.repository.CartRepository
import com.pcxx.food.repository.CatalogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import kotlin.math.round

@Service
class CartService(
    private val cart: CartRepository,
    private val catalog: CatalogRepository
) {

    fun getCart(userId: Long): CartVo {
        val items = cart.findItems(userId)
        val products = catalog.findProductsByIds(items.map { it.productId })
        val vos = items.mapNotNull { item ->
            products[item.productId]?.let { p -> item.toVo(p) }
        }
        return CartVo(
            items = vos,
            totalQuantity = vos.sumOf { it.quantity },
            totalAmount = money(vos.sumOf { it.subtotal })
        )
    }

    @Transactional
    fun add(userId: Long, req: AddCartRequest): CartVo {
        val product = catalog.findProduct(req.productId)
            ?: throw AppException(ErrorCode.NOT_FOUND, "商品不存在")
        cart.addOrIncrease(userId, req.productId, req.quantity)
        return getCart(userId)
    }

    @Transactional
    fun update(userId: Long, productId: Long, req: UpdateCartRequest): CartVo {
        val item = cart.findItem(userId, productId) ?: throw AppException(ErrorCode.NOT_FOUND, "购物车中无此商品")
        if (req.quantity <= 0) cart.remove(userId, productId)
        else cart.setQuantity(userId, productId, req.quantity)
        return getCart(userId)
    }

    @Transactional
    fun remove(userId: Long, productId: Long): CartVo {
        cart.remove(userId, productId)
        return getCart(userId)
    }

    @Transactional
    fun clear(userId: Long): CartVo {
        cart.clear(userId)
        return getCart(userId)
    }

    private fun CartItem.toVo(p: Product) = CartItemVo(
        productId = p.id, name = p.name, imageUrl = p.imageUrl, price = p.price,
        quantity = quantity, subtotal = money(p.price * quantity)
    )

    companion object {
        fun money(v: Double): Double = round(v * 100) / 100
    }
}
