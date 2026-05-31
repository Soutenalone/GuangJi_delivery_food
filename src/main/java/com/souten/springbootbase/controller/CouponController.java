package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.CouponService;
import com.souten.springbootbase.vo.request.CouponClaimVO;
import com.souten.springbootbase.vo.response.CouponVO;
import com.souten.springbootbase.vo.response.UserCouponVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/user/coupon")
public class CouponController {

    private static final Logger log = LoggerFactory.getLogger(CouponController.class);

    @Resource
    private CouponService couponService;

    // 获取可用优惠券列表
    @GetMapping("/list")
    public Result<List<CouponVO>> list(@RequestAttribute("userId") Long userId) {
        return Result.success(couponService.getAvailableCoupons(userId));
    }

    // 领取优惠券（路径变量方式，已有）
    @PostMapping("/claim/{couponId}")
    public Result<Void> claim(@RequestAttribute("userId") Long userId,
                              @PathVariable Long couponId) {
        couponService.claimCoupon(userId, couponId);
        return Result.success();
    }

    /**
     * 领取优惠券（请求体方式）
     * 参数：couponId in body
     */
    @PostMapping("/claim")
    public Result<Void> claimByBody(@RequestAttribute("userId") Long userId,
                                     @Valid @RequestBody CouponClaimVO vo) {
        couponService.claimCoupon(userId, vo.getCouponId());
        log.info("用户领取优惠券(body方式): userId={}, couponId={}", userId, vo.getCouponId());
        return Result.success();
    }

    // 我的优惠券
    @GetMapping("/my")
    public Result<List<UserCouponVO>> myCoupons(@RequestAttribute("userId") Long userId,
                                                 @RequestParam(required = false) Integer status) {
        return Result.success(couponService.getUserCoupons(userId, status));
    }
}
