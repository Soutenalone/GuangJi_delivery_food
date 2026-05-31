package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.Coupon;
import com.souten.springbootbase.entity.UserCoupon;
import com.souten.springbootbase.mapper.CouponMapper;
import com.souten.springbootbase.mapper.UserCouponMapper;
import com.souten.springbootbase.service.CouponService;
import com.souten.springbootbase.vo.response.CouponVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.UserCouponVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CouponServiceImpl implements CouponService {

    private static final Logger log = LoggerFactory.getLogger(CouponServiceImpl.class);

    @Resource
    private CouponMapper couponMapper;

    @Resource
    private UserCouponMapper userCouponMapper;

    @Override
    public List<CouponVO> getAvailableCoupons(Long userId) {
        // 查询所有启用的优惠券
        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Coupon::getStatus, 1);
        wrapper.orderByDesc(Coupon::getCreateTime);
        List<Coupon> coupons = couponMapper.selectList(wrapper);

        // 查询用户已领取的优惠券ID
        LambdaQueryWrapper<UserCoupon> ucWrapper = new LambdaQueryWrapper<>();
        ucWrapper.eq(UserCoupon::getUserId, userId);
        List<UserCoupon> userCoupons = userCouponMapper.selectList(ucWrapper);
        List<Long> claimedIds = userCoupons.stream()
                .map(uc -> uc.getCouponId().longValue()).collect(Collectors.toList());

        LocalDateTime now = LocalDateTime.now();
        List<CouponVO> result = new ArrayList<>();
        for (Coupon coupon : coupons) {
            CouponVO vo = new CouponVO();
            vo.setId(coupon.getId());
            vo.setName(coupon.getName());
            vo.setType(coupon.getType());
            vo.setDiscountValue(coupon.getDiscountValue());
            vo.setMinAmount(coupon.getMinAmount());
            vo.setStatus(coupon.getStatus());
            vo.setStartTime(coupon.getStartTime());
            vo.setEndTime(coupon.getEndTime());
            vo.setClaimed(claimedIds.contains(coupon.getId()));
            // 可用 = 已领取 且 未过期
            boolean available = vo.getClaimed() &&
                    (coupon.getEndTime() == null || coupon.getEndTime().isAfter(now));
            vo.setAvailable(available);
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional
    public void claimCoupon(Long userId, Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getStatus() != 1) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        // 检查是否已领取
        LambdaQueryWrapper<UserCoupon> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(UserCoupon::getUserId, userId);
        checkWrapper.eq(UserCoupon::getCouponId, couponId);
        UserCoupon exist = userCouponMapper.selectOne(checkWrapper);
        if (exist != null) {
            throw new CustomException(ResultCodeEnum.REPEAT_SUBMIT);
        }
        // 检查库存
        if (coupon.getTotalCount() > 0 && coupon.getUsedCount() >= coupon.getTotalCount()) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        // 领取
        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus(0);
        userCouponMapper.insert(uc);
        // 更新已领取数量
        LambdaUpdateWrapper<Coupon> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Coupon::getId, couponId);
        updateWrapper.set(Coupon::getUsedCount, coupon.getUsedCount() + 1);
        couponMapper.update(null, updateWrapper);
        log.info("用户领取优惠券: userId={}, couponId={}", userId, couponId);
    }

    @Override
    public List<UserCouponVO> getUserCoupons(Long userId, Integer status) {
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCoupon::getUserId, userId);
        if (status != null) {
            wrapper.eq(UserCoupon::getStatus, status);
        }
        wrapper.orderByDesc(UserCoupon::getCreateTime);
        List<UserCoupon> list = userCouponMapper.selectList(wrapper);

        return list.stream().map(uc -> {
            UserCouponVO vo = new UserCouponVO();
            vo.setId(uc.getId());
            vo.setCouponId(uc.getCouponId());
            vo.setStatus(uc.getStatus());
            vo.setUseTime(uc.getUseTime());
            Coupon coupon = couponMapper.selectById(uc.getCouponId());
            if (coupon != null) {
                vo.setName(coupon.getName());
                vo.setType(coupon.getType());
                vo.setDiscountValue(coupon.getDiscountValue());
                vo.setMinAmount(coupon.getMinAmount());
                vo.setEndTime(coupon.getEndTime());
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public BigDecimal calculateDiscount(Long userCouponId, BigDecimal goodsAmount) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || uc.getStatus() != 0) {
            return BigDecimal.ZERO;
        }
        Coupon coupon = couponMapper.selectById(uc.getCouponId());
        if (coupon == null || coupon.getStatus() != 1) {
            return BigDecimal.ZERO;
        }
        // 检查过期
        if (coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now())) {
            return BigDecimal.ZERO;
        }
        // 检查门槛
        if (goodsAmount.compareTo(coupon.getMinAmount()) < 0) {
            return BigDecimal.ZERO;
        }
        // 满减
        if (coupon.getType() == 1) {
            return coupon.getDiscountValue();
        }
        // 折扣
        if (coupon.getType() == 2) {
            // discountValue 是折扣率，如 0.85 表示 85折
            BigDecimal discounted = goodsAmount.multiply(coupon.getDiscountValue());
            return goodsAmount.subtract(discounted).setScale(2, BigDecimal.ROUND_HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    @Override
    @Transactional
    public void useCoupon(Long userCouponId, Long orderId) {
        LambdaUpdateWrapper<UserCoupon> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(UserCoupon::getId, userCouponId);
        updateWrapper.set(UserCoupon::getStatus, 1);
        updateWrapper.set(UserCoupon::getUseTime, LocalDateTime.now());
        updateWrapper.set(UserCoupon::getOrderId, orderId);
        userCouponMapper.update(null, updateWrapper);
        log.info("使用优惠券: userCouponId={}, orderId={}", userCouponId, orderId);
    }

    // ===== 管理端实现 =====

    @Override
    public PageVO getPageList(Integer pageNum, Integer pageSize, String name, Integer status) {
        Page<Coupon> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.trim().isEmpty()) {
            wrapper.like(Coupon::getName, name.trim());
        }
        if (status != null) {
            wrapper.eq(Coupon::getStatus, status);
        }
        wrapper.orderByDesc(Coupon::getCreateTime);
        Page<Coupon> result = couponMapper.selectPage(page, wrapper);

        PageVO pageVO = new PageVO();
        List<CouponVO> voList = result.getRecords().stream().map(c -> {
            CouponVO vo = new CouponVO();
            vo.setId(c.getId());
            vo.setName(c.getName());
            vo.setType(c.getType());
            vo.setDiscountValue(c.getDiscountValue());
            vo.setMinAmount(c.getMinAmount());
            vo.setStatus(c.getStatus());
            vo.setStartTime(c.getStartTime());
            vo.setEndTime(c.getEndTime());
            return vo;
        }).collect(Collectors.toList());
        pageVO.setList(voList);
        pageVO.setTotal(result.getTotal());
        return pageVO;
    }

    @Override
    @Transactional
    public void add(Coupon coupon) {
        coupon.setUsedCount(0);
        couponMapper.insert(coupon);
        log.info("新增优惠券: name={}, type={}, discount={}", coupon.getName(), coupon.getType(), coupon.getDiscountValue());
    }

    @Override
    @Transactional
    public void edit(Coupon coupon) {
        int rows = couponMapper.updateById(coupon);
        if (rows == 0) {
            throw new CustomException(ResultCodeEnum.VERSION_ERROR);
        }
        log.info("编辑优惠券: id={}, name={}", coupon.getId(), coupon.getName());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        couponMapper.deleteById(id);
        log.info("删除优惠券: id={}", id);
    }

    @Override
    @Transactional
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        couponMapper.deleteBatchIds(ids);
        log.info("批量删除优惠券: ids={}", ids);
    }
}
