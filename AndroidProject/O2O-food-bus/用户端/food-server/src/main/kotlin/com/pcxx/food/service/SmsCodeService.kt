package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.common.SmsScenes
import com.pcxx.food.config.SmsProperties
import com.pcxx.food.domain.SmsSendResult
import com.pcxx.food.repository.SmsCodeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class SmsCodeService(
    private val codes: SmsCodeRepository,
    private val sender: SmsSender,
    private val props: SmsProperties
) {

    private val random = SecureRandom()

    @Transactional
    fun send(phone: String, scene: String): SmsSendResult {
        val normalized = normalizePhone(phone)
        require(scene in SmsScenes.ALL) { throw AppException(ErrorCode.BAD_REQUEST, "验证码场景无效") }
        val now = System.currentTimeMillis()

        val last = codes.latest(normalized, scene)
        if (last != null && now - last.createdAt < props.intervalSeconds * 1000L) {
            throw AppException(ErrorCode.SMS_TOO_FAST, "验证码发送太频繁，请 ${props.intervalSeconds} 秒后再试")
        }
        if (codes.countSince(normalized, scene, now - ChronoUnit.DAYS.duration.toMillis()) >= props.dailyLimit) {
            throw AppException(ErrorCode.SMS_TOO_FAST, "今日验证码发送次数已达上限")
        }

        val code = buildString(6) { repeat(6) { append(random.nextInt(10)) } }
        val salt = buildString(16) { repeat(16) { append(random.nextInt(16).toString(16)) } }
        val hash = "$salt$${sha256Hex("$salt|$code")}"
        val id = codes.create(normalized, scene, hash, now + props.ttlSeconds * 1000L, now)
        codes.invalidatePending(normalized, scene, id, now)

        val templateCode = SmsScenes.templateCodeFor(scene, props.templateCode, props.bindTemplateCode)
        val devCode = try {
            sender.send(normalized, code, templateCode)
        } catch (e: AppException) {
            codes.markConsumed(id, System.currentTimeMillis())
            throw e
        }
        return SmsSendResult(
            phone = maskPhone(normalized),
            expiresIn = props.ttlSeconds,
            devCode = devCode
        )
    }

    @Transactional
    fun verify(phone: String, scene: String, code: String) {
        val normalized = normalizePhone(phone)
        require(scene in SmsScenes.ALL) { throw AppException(ErrorCode.BAD_REQUEST, "验证码场景无效") }
        val now = System.currentTimeMillis()
        val record = codes.latest(normalized, scene)
            ?: throw AppException(ErrorCode.SMS_CODE_INVALID, "请先获取验证码")

        if (record.consumedAt != null) throw AppException(ErrorCode.SMS_CODE_INVALID, "验证码已使用，请重新获取")
        if (record.expiresAt < now) throw AppException(ErrorCode.SMS_CODE_INVALID, "验证码已过期，请重新获取")
        if (record.attempts >= props.maxAttempts) {
            throw AppException(ErrorCode.SMS_CODE_INVALID, "验证次数过多，请重新获取验证码")
        }

        val actualHash = record.codeHash.substringAfter('$', missingDelimiterValue = "")
        val salt = record.codeHash.substringBefore('$')
        val expected = sha256Hex("$salt|$code")
        if (!constantTimeEquals(expected, actualHash)) {
            codes.incrementAttempts(record.id, now)
            throw AppException(ErrorCode.SMS_CODE_INVALID, "验证码错误")
        }

        codes.markConsumed(record.id, now)
        codes.invalidatePending(normalized, scene, record.id, now)
    }

    fun cleanup() {
        codes.deleteExpired(Instant.now().minus(7, ChronoUnit.DAYS).toEpochMilli())
    }

    private fun normalizePhone(phone: String): String {
        val trimmed = phone.trim().removePrefix("+86").removeSpaces()
        if (!trimmed.matches(Regex("^1[3-9]\\d{9}$"))) {
            throw AppException(ErrorCode.VALIDATION_FAILED, "手机号必须为 11 位中国大陆号码")
        }
        return trimmed
    }

    private fun String.removeSpaces(): String = replace(Regex("[\\s-]"), "")

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }

    private fun maskPhone(phone: String): String =
        if (phone.length == 11) "${phone.substring(0, 3)}****${phone.substring(7)}" else "****"
}
