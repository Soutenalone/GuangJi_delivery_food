package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.OrderStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.service.OrdersService;
import com.souten.springbootbase.vo.request.OrderStatusUpdateVO;
import com.souten.springbootbase.vo.request.OrderUpdateVO;
import com.souten.springbootbase.vo.response.OrderDetailVO;
import com.souten.springbootbase.vo.response.OrderVO;
import com.souten.springbootbase.vo.response.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrdersController {

    private static final Logger log = LoggerFactory.getLogger(OrdersController.class);

    @Resource
    private OrdersService ordersService;

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('order:list')")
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

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('order:detail')")
    public Result detail(@PathVariable Long id,
                         @RequestParam(required = false) Long userId) {
        // userId 由用户端传入（校验订单归属），管理员查询时不传（不做归属校验）
        OrderDetailVO detail = ordersService.getOrderDetail(id, userId);
        if (detail == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        return Result.success(detail);
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('order:accept')")
    public Result accept(@PathVariable Long id) {
        ordersService.acceptOrder(id);
        log.info("订单接单: id={}", id);
        return Result.success();
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('order:status')")
    public Result updateStatus(@PathVariable Long id,
                               @Valid @RequestBody OrderStatusUpdateVO vo) {
        if (!OrderStatusEnum.isValid(vo.getStatus())) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        ordersService.updateOrderStatus(id, vo.getStatus());
        log.info("更新订单状态: id={}, status={}", id, vo.getStatus());
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('order:cancel')")
    public Result cancel(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        ordersService.cancelOrder(id, userId);
        log.info("取消订单: id={}, userId={}", id, userId);
        return Result.success();
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.PUT)
    @PreAuthorize("hasAuthority('order:edit')")
    public Result updateOrder(@PathVariable Long id, @RequestBody OrderUpdateVO vo) {
        ordersService.updateOrder(id, vo);
        log.info("更新订单: id={}", id);
        return Result.success();
    }
}
