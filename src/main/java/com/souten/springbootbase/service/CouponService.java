package com.souten.springbootbase.service;

import com.souten.springbootbase.entity.Coupon;
import com.souten.springbootbase.vo.response.CouponVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.UserCouponVO;
import java.math.BigDecimal;
import java.util.List;

public interface CouponService {
    // 获取所有可用优惠券（用户端）
    List<CouponVO> getAvailableCoupons(Long userId);
    // 用户领取优惠券
    void claimCoupon(Long userId, Long couponId);
    // 获取用户已领取的优惠券
    List<UserCouponVO> getUserCoupons(Long userId, Integer status);
    // 计算优惠金额
    BigDecimal calculateDiscount(Long userCouponId, BigDecimal goodsAmount);
    // 使用优惠券（标记为已使用）
    void useCoupon(Long userCouponId, Long orderId);

    // ===== 管理端 =====
    // 分页查询优惠券列表
    PageVO getPageList(Integer pageNum, Integer pageSize, String name, Integer status);
    // 新增优惠券
    void add(Coupon coupon);
    // 编辑优惠券
    void edit(Coupon coupon);
    // 删除优惠券（逻辑删除）
    void delete(Long id);
    // 批量删除
    void batchDelete(List<Long> ids);
}
