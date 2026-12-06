package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.domain.Address
import com.pcxx.food.domain.AddressRequest
import com.pcxx.food.domain.AddressVo
import com.pcxx.food.repository.AddressRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AddressService(private val addresses: AddressRepository) {

    fun list(userId: Long): List<AddressVo> = addresses.listByUser(userId).map { it.toVo() }

    @Transactional
    fun create(userId: Long, req: AddressRequest): AddressVo {
        validatePhone(req.phone)
        return addresses.create(
            userId, req.receiverName.trim(), req.phone.trim(), req.detailAddress.trim(),
            req.region?.trim()?.takeIf { it.isNotBlank() }, req.isDefault
        ).toVo()
    }

    @Transactional
    fun update(userId: Long, id: Long, req: AddressRequest): AddressVo {
        validatePhone(req.phone)
        requireExists(userId, id)
        return addresses.update(
            userId, id, req.receiverName.trim(), req.phone.trim(), req.detailAddress.trim(),
            req.region?.trim()?.takeIf { it.isNotBlank() }, req.isDefault
        ).toVo()
    }

    @Transactional
    fun setDefault(userId: Long, id: Long): AddressVo {
        requireExists(userId, id)
        addresses.setDefault(userId, id)
        return addresses.findById(userId, id)!!.toVo()
    }

    @Transactional
    fun delete(userId: Long, id: Long) {
        requireExists(userId, id)
        addresses.delete(userId, id)
    }

    private fun requireExists(userId: Long, id: Long) {
        if (addresses.findById(userId, id) == null) throw AppException(ErrorCode.NOT_FOUND, "地址不存在")
    }

    /** +86 中国大陆手机号：11 位，1 开头，第二位 3-9 */
    private fun validatePhone(phone: String) {
        if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) {
            throw AppException(ErrorCode.VALIDATION_FAILED, "手机号必须是 11 位中国大陆号码")
        }
    }

    private fun Address.toVo() = AddressVo(
        id = id,
        receiverName = receiverName,
        phone = phone,
        detailAddress = detailAddress,
        region = region,
        isDefault = isDefault,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
