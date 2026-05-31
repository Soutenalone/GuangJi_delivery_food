package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.OrdersService;
import com.souten.springbootbase.vo.request.UserOrderCreateVO;
import com.souten.springbootbase.vo.response.OrderDetailVO;
import com.souten.springbootbase.vo.response.OrderVO;
import com.souten.springbootbase.vo.response.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 用户端订单接口
 */
@RestController
@RequestMapping({"/api/user/orders", "/api/user/order"})
public class UserOrderController {

    private static final Logger log = LoggerFactory.getLogger(UserOrderController.class);

    @Resource
    private OrdersService ordersService;

    /**
     * 创建订单
     */
    @PostMapping("/create")
    public Result create(@RequestAttribute("userId") Long userId,
                         @Valid @RequestBody UserOrderCreateVO vo) {
        log.info("创建订单参数: userId={}, addressId={}, remark={}, cartIds={}", userId, vo.getAddressId(), vo.getRemark(), vo.getCartIds());
        Long orderId = ordersService.createOrder(userId, vo);
        log.info("用户创建订单成功: userId={}, orderId={}", userId, orderId);
        return Result.success(orderId);
    }

    /**
     * 获取订单列表
     */
    @GetMapping("/list")
    public Result list(@RequestAttribute("userId") Long userId,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) Integer status) {
        String statusStr = status != null ? String.valueOf(status) : null;
        Page<OrderVO> page = ordersService.getUserOrderList(userId, pageNum, pageSize, statusStr);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{id}")
    public Result detail(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        OrderDetailVO vo = ordersService.getOrderDetail(id, userId);
        return Result.success(vo);
    }

    /**
     * 支付订单（重新支付已有订单）
     */
    @PostMapping("/{id}/pay")
    public Result pay(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        ordersService.payOrder(userId, id);
        log.info("用户支付订单成功: userId={}, orderId={}", userId, id);
        return Result.success();
    }

    /**
     * 取消订单
     */
    @PutMapping("/{id}/cancel")
    public Result cancel(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        ordersService.cancelOrder(id, userId);
        log.info("用户取消订单: userId={}, id={}", userId, id);
        return Result.success();
    }

    /**
     * 取消订单（POST 兼容）
     */
    @PostMapping("/{id}/cancel")
    public Result cancelPost(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        return cancel(userId, id);
    }

    /**
     * 确认收货
     */
    @PutMapping("/{id}/confirm")
    public Result confirm(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        ordersService.confirmOrder(id, userId);
        log.info("用户确认收货: userId={}, id={}", userId, id);
        return Result.success();
    }

    /**
     * 确认收货（POST 兼容）
     */
    @PostMapping("/{id}/confirm")
    public Result confirmPost(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        return confirm(userId, id);
    }
}
