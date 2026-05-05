package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.UserOrderCreateVO;
import com.souten.springbootbase.vo.response.OrderDetailVO;
import com.souten.springbootbase.vo.response.OrderVO;

public interface OrdersService {

    Page<OrderVO> getOrderList(Integer pageNum, Integer pageSize, String status, String orderNo, Long userId);

    Page<OrderVO> getUserOrderList(Long userId, Integer pageNum, Integer pageSize, String status);

    OrderDetailVO getOrderDetail(Long id);

    Long createOrder(Long userId, UserOrderCreateVO vo);

    void acceptOrder(Long id);

    void updateOrderStatus(Long id, String status);

    void cancelOrder(Long id);

    void confirmOrder(Long id);
}
