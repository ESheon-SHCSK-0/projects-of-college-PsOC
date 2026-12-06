package com.android.practice.food.data.repo

import com.android.practice.food.core.network.NetworkClient
import com.android.practice.food.core.network.unwrap
import com.android.practice.food.data.model.*

object AuthRepository {
    suspend fun register(username: String, password: String) =
        unwrap { NetworkClient.api.register(RegisterReq(username.trim(), password)) }

    suspend fun login(username: String, password: String): TokenPair =
        unwrap { NetworkClient.api.login(LoginReq(username.trim(), password)) }

    suspend fun sendSmsCode(phone: String, scene: String): SmsCodeVo =
        unwrap { NetworkClient.api.sendSmsCode(SendSmsCodeReq(phone.trim(), scene)) }

    suspend fun registerBySms(phone: String, code: String, username: String, password: String): TokenPair =
        unwrap {
            NetworkClient.api.registerBySms(
                RegisterBySmsReq(phone.trim(), code.trim(), username.trim(), password)
            )
        }

    suspend fun loginBySms(phone: String, code: String): TokenPair =
        unwrap { NetworkClient.api.loginBySms(LoginBySmsReq(phone.trim(), code.trim())) }

    suspend fun refresh(): TokenPair =
        unwrap { NetworkClient.api.refresh(RefreshReq(NetworkClient.tokens().refreshToken)) }

    suspend fun logout() {
        runCatching { NetworkClient.api.logout(LogoutReq(NetworkClient.tokens().refreshToken)) }
        NetworkClient.tokens().clear()
    }

    /** 换绑手机号：旧号与新号验证码都通过后由后端原子更新。 */
    suspend fun changePhone(oldPhone: String, oldCode: String, newPhone: String, newCode: String): UserVo =
        unwrap {
            NetworkClient.api.changePhone(
                ChangePhoneReq(oldPhone.trim(), oldCode.trim(), newPhone.trim(), newCode.trim())
            )
        }

    /** 注销账号：短信验证通过后后端清除数据，成功后清除本地 token。 */
    suspend fun deleteAccount(phone: String, code: String) {
        val env = NetworkClient.api.deleteAccount(DeleteAccountReq(phone.trim(), code.trim()))
        if (env.code != 0) throw RuntimeException(env.message ?: "注销失败")
        NetworkClient.tokens().clear()
    }

    fun isLoggedIn() = NetworkClient.tokens().isLoggedIn()
}

object UserRepository {
    suspend fun profile(): UserVo = unwrap { NetworkClient.api.profile() }
    suspend fun update(req: ProfileUpdateReq): UserVo = unwrap { NetworkClient.api.updateProfile(req) }
    suspend fun changePassword(old: String, new: String) =
        unwrap { NetworkClient.api.changePassword(PasswordReq(old, new)) }
}

object CatalogRepository {
    suspend fun stores(): List<StoreVo> = unwrap { NetworkClient.api.listStores() }
    suspend fun store(storeId: Long): StoreVo = unwrap { NetworkClient.api.storeDetail(storeId) }
}

object CartRepository {
    suspend fun get(): CartVo = unwrap { NetworkClient.api.cart() }
    suspend fun add(productId: Long, quantity: Int = 1): CartVo =
        unwrap { NetworkClient.api.addCart(AddCartReq(productId, quantity)) }
    suspend fun update(productId: Long, quantity: Int): CartVo =
        unwrap { NetworkClient.api.updateCart(productId, UpdateCartReq(quantity)) }
    suspend fun remove(productId: Long): CartVo = unwrap { NetworkClient.api.removeCart(productId) }
    suspend fun clear(): CartVo = unwrap { NetworkClient.api.clearCart() }
}

object OrderRepository {
    suspend fun list(): List<OrderVo> = unwrap { NetworkClient.api.orders() }
    suspend fun recycleBin(): List<OrderVo> = unwrap { NetworkClient.api.recycleBin() }
    suspend fun detail(id: Long): OrderVo = unwrap { NetworkClient.api.orderDetail(id) }
    suspend fun create(storeId: Long, couponId: Long? = null): OrderVo =
        unwrap { NetworkClient.api.createOrder(CreateOrderReq(storeId, couponId)) }
    suspend fun pay(id: Long, method: String): PayResultVo = unwrap { NetworkClient.api.pay(id, PayReq(method)) }
    suspend fun cancel(id: Long): OrderVo = unwrap { NetworkClient.api.cancelOrder(id) }
    suspend fun softDelete(id: Long) { unwrap { NetworkClient.api.deleteOrder(id) } }
    suspend fun batchDelete(ids: List<Long>): BatchDeleteVo =
        unwrap { NetworkClient.api.batchDeleteOrders(BatchDeleteReq(ids)) }
    suspend fun restore(id: Long): OrderVo = unwrap { NetworkClient.api.restoreOrder(id) }
    suspend fun permanentDelete(id: Long) { unwrap { NetworkClient.api.permanentDeleteOrder(id) } }
}

object CouponRepository {
    suspend fun status(): CouponStatusVo = unwrap { NetworkClient.api.couponStatus() }
    suspend fun list(): List<CouponVo> = unwrap { NetworkClient.api.coupons() }
    suspend fun draw(): DrawCouponVo = unwrap { NetworkClient.api.drawCoupon() }
}

object AddressRepository {
    suspend fun list(): List<AddressVo> = unwrap { NetworkClient.api.addresses() }
    suspend fun add(req: AddressReq): AddressVo = unwrap { NetworkClient.api.addAddress(req) }
    suspend fun update(id: Long, req: AddressReq): AddressVo = unwrap { NetworkClient.api.updateAddress(id, req) }
    suspend fun setDefault(id: Long): AddressVo = unwrap { NetworkClient.api.setDefaultAddress(id) }
    suspend fun delete(id: Long) { unwrap { NetworkClient.api.deleteAddress(id) } }
}
