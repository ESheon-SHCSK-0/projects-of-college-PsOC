package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.domain.*
import com.pcxx.food.repository.CatalogRepository
import org.springframework.stereotype.Service

@Service
class CatalogService(private val catalog: CatalogRepository) {

    fun listStores(): List<StoreVo> =
        catalog.findAllStores().map { it.toVo() }

    fun getStore(storeId: Long): StoreVo {
        val store = catalog.findStore(storeId) ?: throw AppException(ErrorCode.NOT_FOUND, "门店不存在")
        val categories = catalog.findCategories(storeId)
        val products = catalog.findProducts(storeId)

        val grouped: List<CategoryVo> = if (categories.isEmpty()) {
            // 无分类分组：有商品则全部归入默认分组"菜单"（虚拟 id=-1，不落库）；否则返回空列表
            if (products.isNotEmpty()) {
                listOf(CategoryVo(id = -1L, name = "菜单", products = products.map { it.toVo() }))
            } else {
                emptyList()
            }
        } else {
            val categoryIds = categories.map { it.id }.toSet()
            val normal = categories.map { cat ->
                CategoryVo(
                    id = cat.id,
                    name = cat.name,
                    products = products.filter { it.categoryId == cat.id }.map { it.toVo() }
                )
            }
            // 孤儿商品（category_id 指向不存在的分类）否则会被静默丢弃，归入默认"菜单"分组
            val orphanProducts = products.filter { it.categoryId !in categoryIds }
            if (orphanProducts.isNotEmpty()) {
                normal + listOf(CategoryVo(id = -1L, name = "菜单", products = orphanProducts.map { it.toVo() }))
            } else {
                normal
            }
        }
        return store.toVo(grouped)
    }

    private fun Store.toVo(categories: List<CategoryVo> = emptyList()) = StoreVo(
        id = id, name = name, imageUrl = imageUrl, distanceKm = distanceKm,
        openStatus = openStatus, description = description,
        address = address, contactPhone = contactPhone, businessHours = businessHours,
        logoUrl = logoUrl, addressImageUrl = addressImageUrl, manager = manager,
        licenseNo = licenseNo, region = region, images = images, categories = categories
    )

    private fun Product.toVo() = ProductVo(
        id = id, name = name, description = description, imageUrl = imageUrl,
        price = price, sales = sales, rating = rating
    )
}
