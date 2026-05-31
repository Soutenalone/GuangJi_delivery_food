package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.enums.OrderStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.service.CouponService;
import com.souten.springbootbase.service.OrdersService;
import com.souten.springbootbase.vo.request.OrderUpdateVO;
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

    @Resource
    private CouponService couponService;

    @Override
    public Page<OrderVO> getOrderList(Integer pageNum, Integer pageSize, String status, String orderNo, Long userId) {
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(status)) {
            try {
                queryWrapper.eq(Orders::getStatus, Integer.valueOf(status));
            } catch (NumberFormatException e) {
                // status 可能是字符串枚举名，尝试匹配
                for (OrderStatusEnum s : OrderStatusEnum.values()) {
                    if (s.getDesc().equals(status) || s.name().equals(status)) {
                        queryWrapper.eq(Orders::getStatus, s.getCode());
                        break;
                    }
                }
            }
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
            vo.setPhone(order.getReceivePhone());
            vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));
            vo.setStatus(order.getStatus());
            // 兼容字段映射
            vo.setRecipientName(order.getReceiveName());
            vo.setRecipientPhone(order.getReceivePhone());
            vo.setRecipientProvince(order.getReceiveProvince());
            vo.setRecipientCity(order.getReceiveCity());
            vo.setRecipientDistrict(order.getReceiveDistrict());
            vo.setRecipientDetail(order.getReceiveDetail());
            String recipientAddress = (order.getReceiveProvince() != null ? order.getReceiveProvince() : "")
                    + (order.getReceiveCity() != null ? order.getReceiveCity() : "")
                    + (order.getReceiveDistrict() != null ? order.getReceiveDistrict() : "")
                    + (order.getReceiveDetail() != null ? order.getReceiveDetail() : "");
            vo.setRecipientAddress(recipientAddress);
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
        if (StringUtils.hasText(status)) {
            try {
                queryWrapper.eq(Orders::getStatus, Integer.valueOf(status));
            } catch (NumberFormatException e) {
                for (OrderStatusEnum s : OrderStatusEnum.values()) {
                    if (s.getDesc().equals(status) || s.name().equals(status)) {
                        queryWrapper.eq(Orders::getStatus, s.getCode());
                        break;
                    }
                }
            }
        }
        queryWrapper.orderByDesc(Orders::getCreateTime);

        Page<Orders> ordersPage = ordersMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Long> orderIds = ordersPage.getRecords().stream()
                .map(Orders::getId)
                .collect(Collectors.toList());

        Map<Long, List<OrderItemVO>> orderItemsMap = new LinkedHashMap<>();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<OrderItem> itemQuery = new LambdaQueryWrapper<>();
            itemQuery.in(OrderItem::getOrderId, orderIds);
            List<OrderItem> allItems = orderItemMapper.selectList(itemQuery);
            for (OrderItem item : allItems) {
                OrderItemVO itemVO = new OrderItemVO();
                BeanUtils.copyProperties(item, itemVO);
                orderItemsMap.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(itemVO);
            }
        }

        List<OrderVO> voList = new ArrayList<>();
        for (Orders order : ordersPage.getRecords()) {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));
            vo.setStatus(order.getStatus());
            vo.setItems(orderItemsMap.getOrDefault(order.getId(), new ArrayList<>()));
            voList.add(vo);
        }

        Page<OrderVO> resultPage = new Page<>(pageNum, pageSize, ordersPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public OrderDetailVO getOrderDetail(Long id, Long userId) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return null;
        }
        if (userId != null && !order.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }

        OrderDetailVO vo = new OrderDetailVO();
        BeanUtils.copyProperties(order, vo);
        vo.setStatusText(OrderStatusEnum.getDesc(order.getStatus()));
        // 兼容字段
        vo.setRecipientName(order.getReceiveName());
        vo.setRecipientPhone(order.getReceivePhone());
        vo.setRecipientProvince(order.getReceiveProvince());
        vo.setRecipientCity(order.getReceiveCity());
        vo.setRecipientDistrict(order.getReceiveDistrict());
        vo.setRecipientDetail(order.getReceiveDetail());
        String recipientAddress = (order.getReceiveProvince() != null ? order.getReceiveProvince() : "")
                + (order.getReceiveCity() != null ? order.getReceiveCity() : "")
                + (order.getReceiveDistrict() != null ? order.getReceiveDistrict() : "")
                + (order.getReceiveDetail() != null ? order.getReceiveDetail() : "");
        vo.setRecipientAddress(recipientAddress);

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
        UserAddress address = userAddressMapper.selectById(vo.getAddressId());
        log.info("createOrder: addressId={}, found={}, addressUserId={}", vo.getAddressId(), address != null, address != null ? address.getUserId() : null);
        if (address == null || !address.getUserId().equals(userId)) {
            log.warn("createOrder: 地址不存在或不属于该用户 userId={}, addressId={}", userId, vo.getAddressId());
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }

        List<Cart> cartItems;
        // 立即购买模式：cartIds 为空，直接用 buyNowGoodsId 创建虚拟购物车
        if (vo.getCartIds() == null || vo.getCartIds().isEmpty()) {
            if (vo.getBuyNowGoodsId() == null) {
                throw new CustomException(ResultCodeEnum.PARAM_ERROR);
            }
            Goods buyNowGoods = goodsMapper.selectById(vo.getBuyNowGoodsId());
            if (buyNowGoods == null || Integer.valueOf(1).equals(buyNowGoods.getDeleted())) {
                throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
            }
            Cart virtualCart = new Cart();
            virtualCart.setId(0L);
            virtualCart.setUserId(userId);
            virtualCart.setGoodsId(vo.getBuyNowGoodsId());
            virtualCart.setQuantity(vo.getBuyNowQuantity() != null ? vo.getBuyNowQuantity() : 1);
            virtualCart.setSnapshotPrice(buyNowGoods.getOriginPrice());
            cartItems = List.of(virtualCart);
            log.info("立即购买模式: userId={}, goodsId={}, quantity={}", userId, vo.getBuyNowGoodsId(), virtualCart.getQuantity());
        } else {
            LambdaQueryWrapper<Cart> cartWrapper = new LambdaQueryWrapper<>();
            cartWrapper.eq(Cart::getUserId, userId);
            cartWrapper.in(Cart::getId, vo.getCartIds());
            cartItems = cartMapper.selectList(cartWrapper);
            if (cartItems == null || cartItems.isEmpty()) {
                throw new CustomException(ResultCodeEnum.PARAM_ERROR);
            }
        }

        // 预检查所有商品库存并立即扣减，防止并发超卖
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Cart cart : cartItems) {
            Goods goods = goodsMapper.selectById(cart.getGoodsId());
            if (goods == null || Integer.valueOf(1).equals(goods.getDeleted())) {
                log.info("创建订单失败: 商品不存在或已删除 goodsId={}", cart.getGoodsId());
                throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
            }
            if (!Integer.valueOf(1).equals(goods.getStatus())) {
                log.info("创建订单失败: 商品已下架 goodsId={}, status={}", cart.getGoodsId(), goods.getStatus());
                throw new CustomException(ResultCodeEnum.GOODS_OFFLINE);
            }

            // 乐观锁版本控制检查
            Integer currentVersion = goods.getVersion();

            // 双重检查库存（防御性编程）
            if (goods.getStock() == null || goods.getStock() < cart.getQuantity()) {
                log.info("创建订单失败: 商品库存不足 goodsId={}, stock={}, requested={}",
                        cart.getGoodsId(), goods.getStock(), cart.getQuantity());
                throw new CustomException(ResultCodeEnum.GOODS_STOCK_INSUFFICIENT);
            }

            // 立即扣减库存（使用乐观锁）
            LambdaUpdateWrapper<Goods> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Goods::getId, cart.getGoodsId());
            updateWrapper.eq(Goods::getVersion, currentVersion); // 乐观锁条件
            updateWrapper.set(Goods::getStock, goods.getStock() - cart.getQuantity());
            updateWrapper.set(Goods::getSalesCount, (goods.getSalesCount() != null ? goods.getSalesCount() : 0) + cart.getQuantity());
            updateWrapper.set(Goods::getVersion, currentVersion + 1); // 版本号+1

            int updatedRows = goodsMapper.update(null, updateWrapper);
            if (updatedRows == 0) {
                // 乐观锁失败，说明数据已被其他事务修改
                log.warn("创建订单失败: 商品版本冲突 goodsId={}, version={}", cart.getGoodsId(), currentVersion);
                throw new CustomException(ResultCodeEnum.VERSION_ERROR);
            }

            BigDecimal itemPrice = cart.getSnapshotPrice() != null ? cart.getSnapshotPrice() : goods.getOriginPrice();
            OrderItem item = new OrderItem();
            item.setOrderId(null);
            item.setGoodsId(goods.getId());
            item.setGoodsName(goods.getName());
            item.setPrice(itemPrice);
            item.setGoodsImage(goods.getImage());
            item.setQuantity(cart.getQuantity());
            BigDecimal subtotal = itemPrice.multiply(BigDecimal.valueOf(cart.getQuantity()));
            item.setSubtotal(subtotal);
            orderItems.add(item);
            totalAmount = totalAmount.add(subtotal);
        }

        // 优惠券扣减
        BigDecimal discountAmount = BigDecimal.ZERO;
        if (vo.getCouponId() != null) {
            discountAmount = couponService.calculateDiscount(vo.getCouponId(), totalAmount);
            if (discountAmount.compareTo(BigDecimal.ZERO) > 0) {
                totalAmount = totalAmount.subtract(discountAmount);
                log.info("优惠券扣减: couponId={}, discount={}", vo.getCouponId(), discountAmount);
            }
        }

        // 钱包支付：扣款
        boolean walletPay = "wallet".equals(vo.getPayMethod());
        if (walletPay) {
            User user = userMapper.selectById(userId);
            if (user == null) {
                throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
            }
            BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            // 开发阶段：注释余额校验，允许扣为负数
            /*
            if (balance.compareTo(totalAmount) < 0) {
                log.info("创建订单失败: 余额不足 userId={}, balance={}, totalAmount={}", userId, balance, totalAmount);
                throw new CustomException(ResultCodeEnum.WALLET_BALANCE_INSUFFICIENT);
            }
            */
            // 扣减余额
            LambdaUpdateWrapper<User> userUpdate = new LambdaUpdateWrapper<>();
            userUpdate.eq(User::getId, userId);
            userUpdate.set(User::getBalance, balance.subtract(totalAmount));
            userMapper.update(null, userUpdate);
            log.info("钱包扣款: userId={}, amount={}, remainBalance={}", userId, totalAmount, balance.subtract(totalAmount));
        }

        String orderNo = generateOrderNo();

        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        // 钱包支付直接设为制作中，无需支付步骤
        if (walletPay) {
            order.setStatus(OrderStatusEnum.MAKING.getCode());
            order.setPayStatus(1);
            order.setPayTime(LocalDateTime.now());
        } else {
            order.setStatus(OrderStatusEnum.PENDING.getCode());
        }
        // 收货信息
        order.setReceiveName(address.getName());
        order.setReceivePhone(address.getPhone());
        order.setReceiveProvince(address.getProvince());
        order.setReceiveCity(address.getCity());
        order.setReceiveDistrict(address.getDistrict());
        order.setReceiveDetail(address.getDetail());
        order.setRemark(vo.getRemark() != null ? vo.getRemark() : "");
        ordersMapper.insert(order);

        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        List<Long> orderedCartIds = cartItems.stream().map(Cart::getId).collect(Collectors.toList());
        cartMapper.delete(new LambdaQueryWrapper<Cart>().in(Cart::getId, orderedCartIds));

        // 标记优惠券为已使用
        if (vo.getCouponId() != null && discountAmount.compareTo(BigDecimal.ZERO) > 0) {
            try {
                couponService.useCoupon(vo.getCouponId(), order.getId());
            } catch (Exception e) {
                log.warn("标记优惠券使用失败: couponId={}, orderId={}", vo.getCouponId(), order.getId(), e);
            }
        }

        log.info("创建订单: userId={}, orderId={}, orderNo={}, totalAmount={}, payMethod={}, status={}",
                userId, order.getId(), orderNo, totalAmount, vo.getPayMethod(), order.getStatus());
        return order.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!order.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        if (!OrderStatusEnum.PENDING.getCode().equals(order.getStatus())) {
            throw new CustomException(ResultCodeEnum.ORDER_CANNOT_PAY);
        }

        // 扣减余额
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }
        BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        // 开发阶段：注释余额校验，允许扣为负数
        /*
        if (balance.compareTo(order.getTotalAmount()) < 0) {
            log.info("支付订单失败: 余额不足 userId={}, balance={}, totalAmount={}", userId, balance, order.getTotalAmount());
            throw new CustomException(ResultCodeEnum.WALLET_BALANCE_INSUFFICIENT);
        }
        */
        // 扣减余额
        LambdaUpdateWrapper<User> userUpdate = new LambdaUpdateWrapper<>();
        userUpdate.eq(User::getId, userId);
        userUpdate.set(User::getBalance, balance.subtract(order.getTotalAmount()));
        userMapper.update(null, userUpdate);
        log.info("钱包扣款: userId={}, amount={}, remainBalance={}", userId, order.getTotalAmount(), balance.subtract(order.getTotalAmount()));

        // 更新订单状态为制作中
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, orderId);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.MAKING.getCode());
        updateWrapper.set(Orders::getPayStatus, 1);
        updateWrapper.set(Orders::getPayTime, LocalDateTime.now());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);

        log.info("订单支付成功: userId={}, orderId={}, orderNo={}, amount={}", userId, orderId, order.getOrderNo(), order.getTotalAmount());
    }

    @Override
    public void acceptOrder(Long id) {
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.MAKING.getCode());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("订单接单: id={}", id);
    }

    @Override
    public void updateOrderStatus(Long id, Integer status) {
        if (!OrderStatusEnum.isValid(status)) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.set(Orders::getStatus, status);
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("更新订单状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id, Long userId) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!order.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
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
    public void confirmOrder(Long id, Long userId) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!order.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);
        updateWrapper.set(Orders::getStatus, OrderStatusEnum.COMPLETED.getCode());
        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("确认收货: id={}, orderNo={}", id, order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrder(Long id, OrderUpdateVO vo) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        LambdaUpdateWrapper<Orders> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Orders::getId, id);

        if (vo.getReceiveName() != null) {
            updateWrapper.set(Orders::getReceiveName, vo.getReceiveName());
        }
        if (vo.getReceivePhone() != null) {
            updateWrapper.set(Orders::getReceivePhone, vo.getReceivePhone());
        }
        if (vo.getReceiveProvince() != null) {
            updateWrapper.set(Orders::getReceiveProvince, vo.getReceiveProvince());
        }
        if (vo.getReceiveCity() != null) {
            updateWrapper.set(Orders::getReceiveCity, vo.getReceiveCity());
        }
        if (vo.getReceiveDistrict() != null) {
            updateWrapper.set(Orders::getReceiveDistrict, vo.getReceiveDistrict());
        }
        if (vo.getReceiveDetail() != null) {
            updateWrapper.set(Orders::getReceiveDetail, vo.getReceiveDetail());
        }
        if (vo.getTotalAmount() != null) {
            updateWrapper.set(Orders::getTotalAmount, vo.getTotalAmount());
        }
        if (vo.getRemark() != null) {
            updateWrapper.set(Orders::getRemark, vo.getRemark());
        }
        if (vo.getLogisticsCompany() != null) {
            updateWrapper.set(Orders::getLogisticsCompany, vo.getLogisticsCompany());
        }
        if (vo.getLogisticsTrackingNo() != null) {
            updateWrapper.set(Orders::getLogisticsTrackingNo, vo.getLogisticsTrackingNo());
        }
        if (vo.getStatus() != null) {
            updateWrapper.set(Orders::getStatus, vo.getStatus());
        }

        updateWrapper.set(Orders::getUpdateTime, LocalDateTime.now());
        ordersMapper.update(null, updateWrapper);
        log.info("更新订单: id={}", id);
    }

    private String generateOrderNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        String randomPart = String.format("%04d", new Random().nextInt(10000));
        return "DD" + datePart + randomPart;
    }
}
