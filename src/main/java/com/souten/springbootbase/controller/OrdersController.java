package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.OrderStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.service.OrdersService;
import com.souten.springbootbase.vo.request.OrderStatusUpdateVO;
import com.souten.springbootbase.vo.response.OrderVO;
import com.souten.springbootbase.vo.response.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 订单管理 Controller
 */
@RestController
@RequestMapping("/api/orders")
public class OrdersController {

    private static final Logger log = LoggerFactory.getLogger(OrdersController.class);

    @Resource
    private OrdersService ordersService;

    /**
     * 订单列表（分页+筛选）
     * 权限：ADMIN / ORDER_ADMIN
     */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String orderNo,
                       @RequestParam(required = false) Long userId) {
        Page<OrderVO> page = ordersService.getOrderList(pageNum, pageSize, status, orderNo, userId);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 订单详情
     * 权限：ADMIN / ORDER_ADMIN
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        Object detail = ordersService.getOrderDetail(id);
        if (detail == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        return Result.success(detail);
    }

    /**
     * 接单
     * 权限：ADMIN / ORDER_ADMIN
     */
    @PostMapping("/{id}/accept")
    public Result accept(@PathVariable Long id) {
        ordersService.acceptOrder(id);
        log.info("订单接单: id={}", id);
        return Result.success();
    }

    /**
     * 更新订单状态
     * 权限：ADMIN / ORDER_ADMIN
     */
    @PostMapping("/{id}/status")
    public Result updateStatus(@PathVariable Long id,
                               @Valid @RequestBody OrderStatusUpdateVO vo) {
        if (!OrderStatusEnum.isValid(vo.getStatus())) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        ordersService.updateOrderStatus(id, vo.getStatus());
        log.info("更新订单状态: id={}, status={}", id, vo.getStatus());
        return Result.success();
    }

    /**
     * 取消订单
     * 权限：ADMIN / ORDER_ADMIN
     */
    @PostMapping("/{id}/cancel")
    public Result cancel(@PathVariable Long id) {
        ordersService.cancelOrder(id);
        log.info("取消订单: id={}", id);
        return Result.success();
    }
}
