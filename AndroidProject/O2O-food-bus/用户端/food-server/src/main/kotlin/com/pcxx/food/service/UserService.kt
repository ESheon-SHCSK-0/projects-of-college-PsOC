package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.common.SmsScenes
import com.pcxx.food.domain.ChangePasswordRequest
import com.pcxx.food.domain.ChangePhoneRequest
import com.pcxx.food.domain.DeleteAccountRequest
import com.pcxx.food.domain.UpdateProfileRequest
import com.pcxx.food.domain.UserVo
import com.pcxx.food.repository.UserRepository
import org.mindrot.jbcrypt.BCrypt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(
    private val users: UserRepository,
    private val sms: SmsCodeService
) {

    fun getProfile(userId: Long): UserVo =
        users.findById(userId)?.toVo() ?: throw AppException(ErrorCode.NOT_FOUND, "用户不存在")

    /** 更新资料：手机号不在此修改，必须走短信换绑流程。 */
    @Transactional
    fun updateProfile(userId: Long, req: UpdateProfileRequest): UserVo =
        users.updateProfile(userId, req.nickname, req.avatar, req.gender, null).toVo()

    @Transactional
    fun changePassword(userId: Long, req: ChangePasswordRequest) {
        val user = users.findById(userId) ?: throw AppException(ErrorCode.NOT_FOUND)
        val credential = users.findCredentialByUsername(user.username) ?: throw AppException(ErrorCode.NOT_FOUND)
        if (!BCrypt.checkpw(req.oldPassword, credential.second)) {
            throw AppException(ErrorCode.BAD_REQUEST, "原密码不正确")
        }
        users.updatePassword(userId, BCrypt.hashpw(req.newPassword, BCrypt.gensalt(10)))
        users.revokeAllRefreshTokens(userId)
    }

    /**
     * 换绑手机号：旧号与新号验证码都通过、且新号未被其他账号占用时，原子更新。
     * 任一校验失败都不修改数据库，因此中途退出/校验失败时绑定信息保持不变。
     */
    @Transactional
    fun changePhone(userId: Long, req: ChangePhoneRequest): UserVo {
        val user = users.findById(userId) ?: throw AppException(ErrorCode.NOT_FOUND, "用户不存在")
        val oldPhone = req.oldPhone.trim()
        val newPhone = req.newPhone.trim()

        if (user.phone.isNullOrBlank()) throw AppException(ErrorCode.BAD_REQUEST, "当前账号未绑定手机号")
        if (oldPhone != user.phone) throw AppException(ErrorCode.BAD_REQUEST, "旧手机号与当前绑定手机号不一致")
        if (newPhone == oldPhone) throw AppException(ErrorCode.BAD_REQUEST, "新手机号不能与当前手机号相同")
        if (users.existsByPhone(newPhone)) throw AppException(ErrorCode.PHONE_TAKEN, "该手机号已被其他账号绑定")

        // 两个验证码都校验通过才继续；任一失败抛异常，事务回滚，绑定信息不变。
        sms.verify(oldPhone, SmsScenes.USER_UNBIND, req.oldCode.trim())
        sms.verify(newPhone, SmsScenes.USER_BIND, req.newCode.trim())

        users.updatePhone(userId, newPhone)
        return users.findById(userId)!!.toVo()
    }

    /** 注销账号：必须短信验证当前绑定手机号。 */
    @Transactional
    fun deleteAccount(userId: Long, req: DeleteAccountRequest) {
        val user = users.findById(userId) ?: throw AppException(ErrorCode.NOT_FOUND, "用户不存在")
        val phone = req.phone.trim()
        if (user.phone.isNullOrBlank() || phone != user.phone) {
            throw AppException(ErrorCode.BAD_REQUEST, "手机号与当前绑定手机号不一致")
        }
        sms.verify(phone, SmsScenes.USER_DELETE, req.code.trim())
        users.deleteAccountCascade(userId)
    }
}
