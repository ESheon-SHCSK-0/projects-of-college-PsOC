package com.pcxx.food.controller

import com.pcxx.food.common.ApiResponse
import com.pcxx.food.domain.CouponStatusVo
import com.pcxx.food.domain.CouponVo
import com.pcxx.food.domain.DrawCouponVo
import com.pcxx.food.security.AuthContext
import com.pcxx.food.service.CouponService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/coupons")
class CouponController(private val coupons: CouponService) {

    /** 抽取状态：今日剩余次数、每日上限、券总数 */
    @GetMapping("/status")
    fun status(): ApiResponse<CouponStatusVo> = ApiResponse.ok(coupons.status(AuthContext.require()))

    /** 我的优惠券列表 */
    @GetMapping
    fun list(): ApiResponse<List<CouponVo>> = ApiResponse.ok(coupons.list(AuthContext.require()))

    /** 随机抽取一张优惠券 */
    @PostMapping("/draw")
    fun draw(): ApiResponse<DrawCouponVo> = ApiResponse.ok(coupons.draw(AuthContext.require()))
}
