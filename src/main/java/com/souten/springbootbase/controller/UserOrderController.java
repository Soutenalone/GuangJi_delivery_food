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
@RequestMapping("/api/user/orders")
public class UserOrderController {

    private static final Logger log = LoggerFactory.getLogger(UserOrderController.class);

    @Resource
    private OrdersService ordersService;

    /**
     * 创建订单
     */
    @PostMapping("/create")
    public Result create(@RequestAttribute("userId") Integer userId,
                         @Valid @RequestBody UserOrderCreateVO vo) {
        Long orderId = ordersService.createOrder(userId.longValue(), vo);
        log.info("用户创建订单: userId={}, orderId={}", userId, orderId);
        return Result.success(orderId);
    }

    /**
     * 获取订单列表
     */
    @GetMapping("/list")
    public Result list(@RequestAttribute("userId") Integer userId,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) Integer status) {
        String statusStr = status != null ? String.valueOf(status) : null;
        Page<OrderVO> page = ordersService.getUserOrderList(userId.longValue(), pageNum, pageSize, statusStr);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        OrderDetailVO vo = ordersService.getOrderDetail(id);
        return Result.success(vo);
    }

    /**
     * 取消订单
     */
    @PutMapping("/{id}/cancel")
    public Result cancel(@PathVariable Long id) {
        ordersService.cancelOrder(id);
        log.info("用户取消订单: id={}", id);
        return Result.success();
    }

    /**
     * 确认收货
     */
    @PutMapping("/{id}/confirm")
    public Result confirm(@PathVariable Long id) {
        ordersService.confirmOrder(id);
        log.info("用户确认收货: id={}", id);
        return Result.success();
    }
}
