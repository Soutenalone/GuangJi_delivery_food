package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.Coupon;
import com.souten.springbootbase.service.CouponService;
import com.souten.springbootbase.vo.response.PageVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/api/admin/coupon")
public class AdminCouponController {

    @Resource
    private CouponService couponService;

    /**
     * 分页查询优惠券列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<PageVO> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "10") Integer pageSize,
                                @RequestParam(required = false) String name,
                                @RequestParam(required = false) Integer status) {
        return Result.success(couponService.getPageList(pageNum, pageSize, name, status));
    }

    /**
     * 新增优惠券
     */
    @PostMapping("/add")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Void> add(@RequestBody Coupon coupon) {
        couponService.add(coupon);
        return Result.success();
    }

    /**
     * 编辑优惠券
     */
    @PutMapping("/edit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Void> edit(@RequestBody Coupon coupon) {
        couponService.edit(coupon);
        return Result.success();
    }

    /**
     * 删除优惠券
     */
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        couponService.delete(id);
        return Result.success();
    }

    /**
     * 批量删除优惠券
     */
    @DeleteMapping("/batchDelete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Result<Void> batchDelete(@RequestParam List<Long> ids) {
        couponService.batchDelete(ids);
        return Result.success();
    }
}
