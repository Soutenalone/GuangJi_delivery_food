package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.OrderUpdateVO;
import com.souten.springbootbase.vo.request.UserOrderCreateVO;
import com.souten.springbootbase.vo.response.OrderDetailVO;
import com.souten.springbootbase.vo.response.OrderVO;

public interface OrdersService {

    Page<OrderVO> getOrderList(Integer pageNum, Integer pageSize, String status, String orderNo, Long userId);

    Page<OrderVO> getUserOrderList(Long userId, Integer pageNum, Integer pageSize, String status);

    OrderDetailVO getOrderDetail(Long id, Long userId);

    Long createOrder(Long userId, UserOrderCreateVO vo);

    void payOrder(Long userId, Long orderId);

    void acceptOrder(Long id);

    void updateOrderStatus(Long id, Integer status);

    void cancelOrder(Long id, Long userId);

    void confirmOrder(Long id, Long userId);

    void updateOrder(Long id, OrderUpdateVO vo);
}
