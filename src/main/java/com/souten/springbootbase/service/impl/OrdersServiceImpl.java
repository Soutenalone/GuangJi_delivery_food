package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.enums.OrderStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.service.OrdersService;
import com.souten.springbootbase.vo.request.UserOrderCreateVO;
import com.souten.springbootbase.vo.response.OrderDetailVO;
import com.souten.springbootbase.vo.response.OrderItemVO;
import com.souten.springbootbase.vo.response.OrderVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单 Service 实现
 * 优化：添加逻辑删除过滤，使用 OrderStatusEnum 替代 switch，修复订单号碰撞
 */
@Service
public class OrdersServiceImpl implements OrdersService {

    private static final Logger log = LoggerFactory.getLogger(OrdersServiceImpl.class);

    @Resource
    private OrdersMapper ordersMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private CartMapper cartMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private UserAddressMapper userAddressMapper;

    @Override
    public Page<OrderVO> getOrderList(Integer pageNum, Integer pageSize, String status, String orderNo, Long userId) {
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getDeleted, 0);

        if (StringUtils.hasText(status)) {
            queryWrapper.eq(Orders::getStatus, status);
        }
        if (StringUtils.hasText(orderNo)) {
            queryWrapper.like(Orders::getOrderNo, orderNo);
        }
        if (userId != null) {
            queryWrapper.eq(Orders::getUserId, userId);
        }

        queryWrapper.orderByDesc(Orders::getCreateTime);

        Page<Orders> ordersPage = ordersMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Long> userIds = ordersPage.getRecords().stream()
                .map(Orders::getUserId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> userNameMap = new LinkedHashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            for (User user : users) {
                userNameMap.put(user.getId(), user.getNickname());
            }
        }

        List<OrderVO> voList = new ArrayList<>();
        for (Orders order : ordersPage.getRecords()) {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setUserName(userNameMap.getOrDefault(order.getUserId(), ""));
            vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));
            voList.add(vo);
        }

        Page<OrderVO> resultPage = new Page<>(pageNum, pageSize, ordersPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public Page<OrderVO> getUserOrderList(Long userId, Integer pageNum, Integer pageSize, String status) {
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getUserId, userId);
        queryWrapper.eq(Orders::getDeleted, 0);
        if (StringUtils.hasText(status)) {
            queryWrapper.eq(Orders::getStatus, status);
        }
        queryWrapper.orderByDesc(Orders::getCreateTime);

        Page<Orders> ordersPage = ordersMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<OrderVO> voList = new ArrayList<>();
        for (Orders order : ordersPage.getRecords()) {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));
            voList.add(vo);
        }

        Page<OrderVO> resultPage = new Page<>(pageNum, pageSize, ordersPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public OrderDetailVO getOrderDetail(Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null || order.getDeleted() == 1) {
            return null;
        }

        OrderDetailVO vo = new OrderDetailVO();
        BeanUtils.copyProperties(order, vo);
        vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));

        User user = userMapper.selectById(order.getUserId());
        if (user != null) {
            vo.setUserName(user.getNickname());
        }

        LambdaQueryWrapper<OrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(OrderItem::getOrderId, id);
        List<OrderItem> orderItems = orderItemMapper.selectList(itemWrapper);

        List<OrderItemVO> itemVOs = new ArrayList<>();
        for (OrderItem item : orderItems) {
            OrderItemVO itemVO = new OrderItemVO();
            BeanUtils.copyProperties(item, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(Long userId, UserOrderCreateVO vo) {
        // 1. 验证地址
        UserAddress address = userAddressMapper.selectById(vo.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }

        // 2. 获取购物车商品
        LambdaQueryWrapper<Cart> cartWrapper = new LambdaQueryWrapper<>();
        cartWrapper.eq(Cart::getUserId, userId);
        if (vo.getCartIds() != null && !vo.getCartIds().isEmpty()) {
            cartWrapper.in(Cart::getId, vo.getCartIds());
        }
        List<Cart> cartItems = cartMapper.selectList(cartWrapper);
        if (cartItems == null || cartItems.isEmpty()) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }

        // 3. 构建订单明细并计算总价
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Cart cart : cartItems) {
            Goods goods = goodsMapper.selectById(cart.getGoodsId());
            if (goods == null || goods.getDeleted() == 1 || !Integer.valueOf(1).equals(goods.getStatus())) {
                throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
            }

            OrderItem item = new OrderItem();
            item.setOrderId(null);
            item.setGoodsId(goods.getId());
            item.setGoodsName(goods.getGoodsName());
            item.setPrice(goods.getPrice());
            item.setQuantity(cart.getQuantity());
            BigDecimal subtotal = goods.getPrice().multiply(BigDecimal.valueOf(cart.getQuantity()));
            item.setSubtotal(subtotal);
            orderItems.add(item);
            totalAmount = totalAmount.add(subtotal);
        }

        // 4. 生成订单号（日期+时间戳+随机数，避免碰撞）
        String orderNo = generateOrderNo();

        // 5. 创建订单
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatusEnum.PENDING.getCode());
        order.setRemark(vo.getRemark());
        order.setAddressId(address.getId());
        order.setRecipientName(address.getName());
        order.setRecipientPhone(address.getPhone());
        String fullAddress = (address.getProvince() != null ? address.getProvince() : "")
                + (address.getCity() != null ? address.getCity() : "")
                + (address.getDistrict() != null ? address.getDistrict() : "")
                + (address.getDetail() != null ? address.getDetail() : "");
        order.setRecipientAddress(fullAddress);
        ordersMapper.insert(order);

        // 6. 插入订单明细
        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        // 7. 移除已结算的购物车商品
        List<Long> orderedCartIds = cartItems.stream().map(Cart::getId).collect(Collectors.toList());
        cartMapper.delete(new LambdaQueryWrapper<Cart>().in(Cart::getId, orderedCartIds));

        log.info("创建订单: userId={}, orderId={}, orderNo={}, totalAmount={}", userId, order.getId(), orderNo, totalAmount);
        return order.getId();
    }

    @Override
    public void acceptOrder(Long id) {
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.eq(Orders::getDeleted, 0);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.MAKING.getCode());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("订单接单: id={}", id);
    }

    @Override
    public void updateOrderStatus(Long id, String status) {
        if (!OrderStatusEnum.isValid(status)) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.eq(Orders::getDeleted, 0);
        updateWrapper.set(Orders::getStatus, status);
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("更新订单状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null || order.getDeleted() == 1) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!OrderStatusEnum.PENDING.getCode().equals(order.getStatus())) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.CANCELLED.getCode());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("取消订单: id={}, orderNo={}", id, order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrder(Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null || order.getDeleted() == 1) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.COMPLETED.getCode());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("确认收货: id={}, orderNo={}", id, order.getOrderNo());
    }

    /**
     * 生成唯一订单号：DD + 日期(6位) + 时间(6位) + 随机数(4位)
     */
    private String generateOrderNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        String randomPart = String.format("%04d", new Random().nextInt(10000));
        return "DD" + datePart + randomPart;
    }
}
