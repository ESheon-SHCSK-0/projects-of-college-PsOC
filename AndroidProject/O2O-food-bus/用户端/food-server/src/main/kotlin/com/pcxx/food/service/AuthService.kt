package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.common.SmsScenes
import com.pcxx.food.config.AppProperties
import com.pcxx.food.domain.*
import com.pcxx.food.repository.UserRepository
import com.pcxx.food.security.JwtTokenProvider
import org.mindrot.jbcrypt.BCrypt
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val users: UserRepository,
    private val jwt: JwtTokenProvider,
    private val props: AppProperties,
    private val sms: SmsCodeService
) {

    /** 已停用用户名密码注册：所有新账号必须通过手机号验证码注册。 */
    fun register(req: RegisterRequest): UserVo {
        throw AppException(ErrorCode.BAD_REQUEST, "请使用手机号验证码注册")
    }

    /** 手机号验证码注册：注册成功后直接签发令牌，APP 无需再跳登录页。 */
    @Transactional
    fun registerBySms(req: RegisterBySmsRequest): TokenPair {
        val username = req.username.trim()
        val phone = req.phone.trim()
        if (users.existsByUsername(username)) throw AppException(ErrorCode.USERNAME_TAKEN)
        if (users.existsByPhone(phone)) throw AppException(ErrorCode.PHONE_TAKEN, "手机号已被注册")
        sms.verify(phone, SmsScenes.USER_REGISTER, req.code)
        val hash = BCrypt.hashpw(req.password, BCrypt.gensalt(10))
        val user = users.create(username, hash, phone)
        return issueTokens(user)
    }

    /** 手机号验证码登录：仅允许已绑定手机号的账号登录。 */
    @Transactional
    fun loginBySms(req: LoginBySmsRequest): TokenPair {
        val phone = req.phone.trim()
        val user = users.findByPhone(phone)
            ?: throw AppException(ErrorCode.INVALID_CREDENTIALS, "该手机号尚未注册")
        sms.verify(phone, SmsScenes.USER_LOGIN, req.code)
        return issueTokens(user)
    }

    @Transactional
    fun login(req: LoginRequest): TokenPair {
        val record = users.findCredentialByUsername(req.username.trim())
            ?: throw AppException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误")
        if (!BCrypt.checkpw(req.password, record.second)) {
            throw AppException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误")
        }
        val user = users.findById(record.first) ?: throw AppException(ErrorCode.INVALID_CREDENTIALS)
        return issueTokens(user)
    }

    @Transactional
    fun refresh(req: RefreshRequest): TokenPair {
        val claims = try { jwt.parse(req.refreshToken) } catch (e: AppException) {
            throw AppException(ErrorCode.TOKEN_EXPIRED, "刷新令牌已失效，请重新登录")
        }
        if (claims["type"] != "refresh") throw AppException(ErrorCode.UNAUTHORIZED, "令牌类型错误")
        val tokenHash = jwt.hashToken(req.refreshToken)
        val stored = users.findRefreshToken(tokenHash)
            ?: throw AppException(ErrorCode.UNAUTHORIZED, "刷新令牌无效")
        if (stored.revoked || stored.expiresAt < System.currentTimeMillis()) {
            throw AppException(ErrorCode.TOKEN_EXPIRED, "刷新令牌已失效，请重新登录")
        }
        val user = users.findById(stored.userId) ?: throw AppException(ErrorCode.UNAUTHORIZED)
        // 刷新令牌轮换：作废旧令牌，签发新令牌对
        users.revokeRefreshToken(tokenHash)
        return issueTokens(user)
    }

    @Transactional
    fun logout(refreshToken: String?) {
        refreshToken?.let { users.revokeRefreshToken(jwt.hashToken(it)) }
    }

    private fun issueTokens(user: com.pcxx.food.domain.User): TokenPair {
        val access = jwt.generateAccessToken(user.id, user.username)
        val refresh = jwt.generateRefreshToken(user.id)
        users.saveRefreshToken(user.id, jwt.hashToken(refresh), System.currentTimeMillis() + props.jwt.refreshTtlMs)
        return TokenPair(
            accessToken = access,
            refreshToken = refresh,
            expiresIn = props.jwt.accessTtlMs / 1000,
            user = user.toVo()
        )
    }

}

fun com.pcxx.food.domain.User.toVo() = UserVo(
    id = id, username = username, nickname = nickname, avatar = avatar,
    gender = gender, phone = phone
)
