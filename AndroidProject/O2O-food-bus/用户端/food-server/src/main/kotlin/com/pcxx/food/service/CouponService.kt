package com.pcxx.food.service

import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.domain.Coupon
import com.pcxx.food.domain.CouponStatusVo
import com.pcxx.food.domain.CouponVo
import com.pcxx.food.domain.DrawCouponVo
import com.pcxx.food.repository.CouponRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import kotlin.random.Random

@Service
class CouponService(private val coupons: CouponRepository) {

    companion object {
        const val DAILY_LIMIT = 5
        // 大额满减：满 100/150/200 减 20/30/50；小额满减：满 30/50/60 减 5/8/10
        private val BIG = listOf(20.0 to 100.0, 30.0 to 150.0, 50.0 to 200.0)
        private val SMALL = listOf(5.0 to 30.0, 8.0 to 50.0, 10.0 to 60.0)
    }

    fun status(userId: Long): CouponStatusVo {
        val used = coupons.todayCount(userId)
        val list = coupons.listByUser(userId)
        return CouponStatusVo(
            remainingToday = (DAILY_LIMIT - used).coerceAtLeast(0),
            dailyLimit = DAILY_LIMIT,
            total = list.size
        )
    }

    fun list(userId: Long): List<CouponVo> = coupons.listByUser(userId).map { it.toVo() }

    @Transactional
    fun draw(userId: Long): DrawCouponVo {
        val todayUsed = coupons.todayCount(userId)
        if (todayUsed >= DAILY_LIMIT) {
            throw AppException(ErrorCode.BAD_REQUEST, "今日抽取次数已用完（每天限 $DAILY_LIMIT 次）")
        }

        // 大额/小额各 50% 概率，金额与门槛随机组合
        val isBig = Random.nextBoolean()
        val (amount, threshold) = if (isBig) BIG.random() else SMALL.random()
        val prefix = if (isBig) "大额满减券" else "小额满减券"
        val title = "${prefix}：满${threshold.toInt()}减${amount.toInt()}"

        // 有效期 1-8 天随机（含 1 和 8）
        val days = Random.nextInt(1, 9)
        val now = System.currentTimeMillis()
        val expireAt = now + days * 24L * 60 * 60 * 1000

        val coupon = coupons.create(userId, amount, threshold, title, expireAt, now)
        coupons.recordDraw(userId)
        val remaining = (DAILY_LIMIT - coupons.todayCount(userId)).coerceAtLeast(0)
        return DrawCouponVo(coupon.toVo(), remaining)
    }

    private fun Coupon.toVo() = CouponVo(
        id = id,
        amount = amount,
        threshold = threshold,
        title = title,
        expireAt = expireAt,
        used = used,
        createdAt = createdAt
    )
}
