package com.pcxx.bus.service

import com.pcxx.bus.common.AppException
import com.pcxx.bus.common.ErrorCode
import com.pcxx.bus.common.SmsScenes
import com.pcxx.bus.domain.*
import com.pcxx.bus.repository.CategoryRepository
import com.pcxx.bus.repository.MerchantOrderRepository
import com.pcxx.bus.repository.MerchantRepository
import com.pcxx.bus.repository.ProductRepository
import com.pcxx.bus.repository.StoreRepository
import com.pcxx.bus.security.MerchantJwt
import org.mindrot.jbcrypt.BCrypt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MerchantService(
    private val repo: MerchantRepository,
    private val jwt: MerchantJwt,
    private val sms: SmsCodeService
) {
    /** 已停用用户名密码注册：所有新账号必须通过手机号验证码注册。 */
    fun register(req: RegisterRequest): LoginResponse {
        throw AppException(ErrorCode.BAD_REQUEST, "请使用手机号验证码注册")
    }

    /** 商家手机号验证码注册：成功后直接返回登录态。 */
    @Transactional
    fun registerBySms(req: RegisterBySmsRequest): LoginResponse {
        val username = req.username.trim()
        val phone = req.phone.trim()
        if (repo.existsByUsername(username)) throw AppException(ErrorCode.USERNAME_TAKEN, "用户名已被占用")
        if (repo.existsByPhone(phone)) throw AppException(ErrorCode.PHONE_TAKEN, "手机号已被注册")
        sms.verify(phone, SmsScenes.MERCHANT_REGISTER, req.code)
        val hash = BCrypt.hashpw(req.password, BCrypt.gensalt(10))
        val id = repo.create(username, hash, req.nickname?.takeIf { it.isNotBlank() }, phone, System.currentTimeMillis())
        val merchant = repo.findById(id) ?: throw AppException(ErrorCode.INTERNAL, "注册失败")
        return LoginResponse(jwt.issue(id, merchant.username), merchant.toVo())
    }

    /** 商家手机号验证码登录：仅允许已绑定手机号的商家账号登录。 */
    fun loginBySms(req: LoginBySmsRequest): LoginResponse {
        val phone = req.phone.trim()
        val merchant = repo.findByPhone(phone)
            ?: throw AppException(ErrorCode.INVALID_CREDENTIALS, "该手机号尚未注册商家账号")
        sms.verify(phone, SmsScenes.MERCHANT_LOGIN, req.code)
        return LoginResponse(jwt.issue(merchant.id, merchant.username), merchant.toVo())
    }

    fun login(req: LoginRequest): LoginResponse {
        val merchant = repo.findByUsername(req.username)
            ?: throw AppException(ErrorCode.INVALID_CREDENTIALS)
        if (!BCrypt.checkpw(req.password, merchant.passwordHash)) throw AppException(ErrorCode.INVALID_CREDENTIALS)
        return LoginResponse(jwt.issue(merchant.id, merchant.username), merchant.toVo())
    }

    fun profile(id: Long): MerchantVo =
        repo.findById(id)?.toVo() ?: throw AppException(ErrorCode.UNAUTHORIZED, "账号不存在")

    /**
     * 换绑手机号：旧号与新号验证码都通过、且新号未被其他商家占用时，原子更新。
     */
    @Transactional
    fun changePhone(merchantId: Long, req: ChangePhoneRequest): MerchantVo {
        val merchant = repo.findById(merchantId) ?: throw AppException(ErrorCode.NOT_FOUND, "账号不存在")
        val oldPhone = req.oldPhone.trim()
        val newPhone = req.newPhone.trim()

        if (merchant.phone.isNullOrBlank()) throw AppException(ErrorCode.BAD_REQUEST, "当前账号未绑定手机号")
        if (oldPhone != merchant.phone) throw AppException(ErrorCode.BAD_REQUEST, "旧手机号与当前绑定手机号不一致")
        if (newPhone == oldPhone) throw AppException(ErrorCode.BAD_REQUEST, "新手机号不能与当前手机号相同")
        if (repo.existsByPhone(newPhone)) throw AppException(ErrorCode.PHONE_TAKEN, "该手机号已被其他账号绑定")

        sms.verify(oldPhone, SmsScenes.MERCHANT_UNBIND, req.oldCode.trim())
        sms.verify(newPhone, SmsScenes.MERCHANT_BIND, req.newCode.trim())

        repo.updatePhone(merchantId, newPhone)
        return repo.findById(merchantId)!!.toVo()
    }

    /** 注销账号：必须短信验证当前绑定手机号。 */
    @Transactional
    fun deleteAccount(merchantId: Long, req: DeleteAccountRequest) {
        val merchant = repo.findById(merchantId) ?: throw AppException(ErrorCode.NOT_FOUND, "账号不存在")
        val phone = req.phone.trim()
        if (merchant.phone.isNullOrBlank() || phone != merchant.phone) {
            throw AppException(ErrorCode.BAD_REQUEST, "手机号与当前绑定手机号不一致")
        }
        sms.verify(phone, SmsScenes.MERCHANT_DELETE, req.code.trim())
        repo.deleteAccountCascade(merchantId)
    }

    private fun Merchant.toVo() = MerchantVo(id, username, nickname, phone)
}

@Service
class StoreService(
    private val stores: StoreRepository,
    private val products: ProductRepository,
    private val categoryService: CategoryService
) {
    fun list(ownerId: Long): List<StoreVo> = stores.findByOwner(ownerId)

    fun detail(ownerId: Long, storeId: Long): StoreVo {
        val store = stores.findOwned(ownerId, storeId) ?: throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        return store.copy(products = products.list(storeId), categories = categoryService.listRaw(storeId))
    }

    @Transactional
    fun create(ownerId: Long, req: StoreRequest): StoreVo {
        validate(req)
        val id = stores.create(ownerId, req, System.currentTimeMillis())
        return detail(ownerId, id)
    }

    @Transactional
    fun update(ownerId: Long, storeId: Long, req: StoreRequest): StoreVo {
        validate(req)
        if (!stores.update(ownerId, storeId, req, System.currentTimeMillis()))
            throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        return detail(ownerId, storeId)
    }

    @Transactional
    fun setOpenStatus(ownerId: Long, storeId: Long, openStatus: String): StoreVo {
        if (openStatus !in setOf("open", "closed"))
            throw AppException(ErrorCode.VALIDATION_FAILED, "营业状态只能为 open 或 closed")
        if (!stores.updateOpenStatus(ownerId, storeId, openStatus, System.currentTimeMillis()))
            throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        return detail(ownerId, storeId)
    }

    @Transactional
    fun delete(ownerId: Long, storeId: Long) {
        if (!stores.softDelete(ownerId, storeId, System.currentTimeMillis()))
            throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
    }

    private fun validate(req: StoreRequest) {
        if (req.name.isBlank()) throw AppException(ErrorCode.VALIDATION_FAILED, "店铺名称不能为空")
        if (req.manager.isBlank()) throw AppException(ErrorCode.VALIDATION_FAILED, "负责人不能为空")
    }
}

@Service
class ProductService(
    private val stores: StoreRepository,
    private val products: ProductRepository,
    private val categories: CategoryRepository
) {
    fun list(ownerId: Long, storeId: Long): List<ProductVo> {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        return products.list(storeId)
    }

    @Transactional
    fun create(ownerId: Long, storeId: Long, req: ProductRequest): ProductVo {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        if (req.price <= 0) throw AppException(ErrorCode.VALIDATION_FAILED, "商品价格必须大于 0")
        val categoryId = req.categoryId?.takeIf { it > 0 }?.also {
            if (categories.findCategory(storeId, it) == null)
                throw AppException(ErrorCode.VALIDATION_FAILED, "分组不存在")
        } ?: categories.ensureDefaultCategory(storeId)
        val id = products.create(storeId, categoryId, req.name.trim(), req.description, req.imageUrl, req.price, req.sortOrder)
        return products.findById(id) ?: throw AppException(ErrorCode.INTERNAL, "创建商品失败")
    }

    @Transactional
    fun update(ownerId: Long, productId: Long, req: ProductRequest): ProductVo {
        val product = products.findOwnedProduct(ownerId, productId) ?: throw AppException(ErrorCode.NOT_FOUND, "商品不存在")
        if (req.price <= 0) throw AppException(ErrorCode.VALIDATION_FAILED, "商品价格必须大于 0")
        val categoryId = req.categoryId?.takeIf { it > 0 }
            ?.takeIf { categories.findCategory(product.storeId, it) != null }
            ?: product.categoryId
        if (!products.update(productId, req.name.trim(), req.description, req.imageUrl, req.price, req.sortOrder, categoryId))
            throw AppException(ErrorCode.NOT_FOUND, "商品不存在")
        return products.findById(productId)!!
    }

    @Transactional
    fun delete(ownerId: Long, productId: Long) {
        if (products.findOwnedProduct(ownerId, productId) == null) throw AppException(ErrorCode.NOT_FOUND, "商品不存在")
        products.delete(productId)
    }
}

@Service
class CategoryService(
    private val stores: StoreRepository,
    private val categories: CategoryRepository
) {
    fun list(ownerId: Long, storeId: Long): List<CategoryVo> {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        return categories.listCategories(storeId)
    }

    /** 供 StoreService.detail 使用：归属已由调用方校验，此处不再重复查询店铺。 */
    fun listRaw(storeId: Long): List<CategoryVo> = categories.listCategories(storeId)

    @Transactional
    fun create(ownerId: Long, storeId: Long, req: CategoryReq): CategoryVo {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        val name = req.name.trim()
        if (name.isBlank()) throw AppException(ErrorCode.VALIDATION_FAILED, "分组名称不能为空")
        val id = categories.createCategory(storeId, name, req.sortOrder)
        return CategoryVo(id, name, req.sortOrder)
    }

    @Transactional
    fun update(ownerId: Long, storeId: Long, categoryId: Long, req: CategoryReq): CategoryVo {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        val existing = categories.findCategory(storeId, categoryId) ?: throw AppException(ErrorCode.NOT_FOUND, "分组不存在")
        val name = req.name.trim()
        if (name.isBlank()) throw AppException(ErrorCode.VALIDATION_FAILED, "分组名称不能为空")
        if (!categories.updateCategory(storeId, categoryId, name, req.sortOrder))
            throw AppException(ErrorCode.NOT_FOUND, "分组不存在")
        return existing.copy(name = name, sortOrder = req.sortOrder)
    }

    @Transactional
    fun delete(ownerId: Long, storeId: Long, categoryId: Long) {
        if (stores.findOwned(ownerId, storeId) == null) throw AppException(ErrorCode.NOT_FOUND, "店铺不存在")
        if (categories.findCategory(storeId, categoryId) == null) throw AppException(ErrorCode.NOT_FOUND, "分组不存在")
        categories.deleteCategory(storeId, categoryId)
    }
}

@Service
class MerchantOrderService(private val repo: MerchantOrderRepository) {
    fun listOrders(merchantId: Long): List<MerchantOrderVo> = repo.listOrders(merchantId)
}
