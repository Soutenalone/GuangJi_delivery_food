package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.vo.request.UserOrderCreateVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 客服 Function Calling 工具集
 * 所有 @Tool 方法会被 Spring AI 自动注册，LLM 根据用户问题自主调用
 */
@Component
public class AiChatTools {

    private static final Logger log = LoggerFactory.getLogger(AiChatTools.class);

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private CategoryMapper categoryMapper;

    @Resource
    private OrdersMapper ordersMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private ReviewMapper reviewMapper;

    @Resource
    private UserAddressMapper userAddressMapper;

    @Resource
    private OrdersService ordersService;

    // ======================== 菜品查询工具 ========================

    @Tool(description = "根据菜品名称查询单个菜品的详细信息，包括价格、库存、描述、是否热销。参数：菜品名称（如：叉烧饭、梅菜扣肉）")
    public String queryGoodsInfo(@ToolParam(description = "菜品名称") String goodsName) {
        log.info("[Tool] queryGoodsInfo: goodsName={}", goodsName);
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Goods::getName, goodsName)
                .eq(Goods::getDeleted, 0)
                .last("LIMIT 1");
        Goods goods = goodsMapper.selectOne(wrapper);
        if (goods == null) {
            return "未找到菜品：" + goodsName;
        }
        String categoryName = "";
        if (goods.getCategoryId() != null) {
            Category cat = categoryMapper.selectById(goods.getCategoryId());
            if (cat != null) categoryName = cat.getName();
        }
        return String.format("【%s】原价：%s元，促销价：%s元，库存：%s，分类：%s，%s，描述：%s",
                goods.getName(),
                goods.getOriginPrice(),
                goods.getPromotionPrice() != null ? goods.getPromotionPrice() : "无",
                goods.getStock(),
                categoryName,
                goods.getIsHot() != null && goods.getIsHot() == 1 ? "【热销】" : "",
                goods.getDetail() != null ? goods.getDetail() : "无");
    }

    @Tool(description = "查询所有上架菜品的名称和价格列表，按分类分组展示")
    public String queryAllGoodsPrice() {
        log.info("[Tool] queryAllGoodsPrice");
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Goods::getStatus, 1).eq(Goods::getDeleted, 0);
        List<Goods> goodsList = goodsMapper.selectList(wrapper);
        if (goodsList.isEmpty()) {
            return "当前没有在售菜品";
        }
        LambdaQueryWrapper<Category> catWrapper = new LambdaQueryWrapper<>();
        catWrapper.eq(Category::getDeleted, 0);
        List<Category> categories = categoryMapper.selectList(catWrapper);

        StringBuilder sb = new StringBuilder("【当前在售菜品价格表】\n");
        for (Category cat : categories) {
            List<Goods> catGoods = goodsList.stream()
                    .filter(g -> cat.getId().equals(g.getCategoryId()))
                    .collect(Collectors.toList());
            if (!catGoods.isEmpty()) {
                sb.append("--- ").append(cat.getName()).append(" ---\n");
                for (Goods g : catGoods) {
                    sb.append(String.format("· %s：%s元%s%s\n",
                            g.getName(),
                            g.getPromotionPrice() != null ? g.getPromotionPrice() : g.getOriginPrice(),
                            g.getPromotionPrice() != null ? "（原价" + g.getOriginPrice() + "元）" : "",
                            g.getIsHot() != null && g.getIsHot() == 1 ? "【热销】" : ""));
                }
            }
        }
        sb.append("共 ").append(goodsList.size()).append(" 道菜品在售");
        return sb.toString();
    }

    @Tool(description = "根据关键词模糊搜索菜品，返回匹配的菜品列表。参数：搜索关键词（如：饭、鸡、牛肉）")
    public String searchGoods(@ToolParam(description = "搜索关键词") String keyword) {
        log.info("[Tool] searchGoods: keyword={}", keyword);
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Goods::getName, keyword)
                .eq(Goods::getDeleted, 0)
                .last("LIMIT 10");
        List<Goods> goodsList = goodsMapper.selectList(wrapper);
        if (goodsList.isEmpty()) {
            return "未找到包含「" + keyword + "」的菜品";
        }
        StringBuilder sb = new StringBuilder("找到以下菜品：\n");
        for (Goods g : goodsList) {
            sb.append(String.format("· %s：%s元，库存：%s%s\n",
                    g.getName(),
                    g.getPromotionPrice() != null ? g.getPromotionPrice() : g.getOriginPrice(),
                    g.getStock(),
                    g.getIsHot() != null && g.getIsHot() == 1 ? "【热销】" : ""));
        }
        return sb.toString();
    }

    // ======================== 用户查询工具 ========================

    @Tool(description = "根据手机号查询用户信息，包括昵称、VIP等级、余额。参数：手机号（如：13800138000）")
    public String queryUserInfo(@ToolParam(description = "用户手机号") String phone) {
        log.info("[Tool] queryUserInfo: phone={}", phone);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone).eq(User::getDeleted, 0).last("LIMIT 1");
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            return "未找到手机号为 " + phone + " 的用户";
        }
        String vipLabel = switch (user.getVipLevel() != null ? user.getVipLevel() : 0) {
            case 1 -> "白银会员";
            case 2 -> "黄金会员";
            case 3 -> "钻石会员";
            default -> "普通会员";
        };
        return String.format("用户：%s，昵称：%s，VIP等级：%s，余额：%s元，积分：%s",
                user.getPhone(), user.getNickname(), vipLabel,
                user.getBalance(), user.getPoints());
    }

    // ======================== 订单查询工具 ========================

    @Tool(description = "根据用户ID查询最近订单列表，包含订单号、状态、金额、时间。参数：用户ID（数字）")
    public String queryUserOrders(@ToolParam(description = "用户ID") Long userId) {
        log.info("[Tool] queryUserOrders: userId={}", userId);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Orders::getUserId, userId)
                .orderByDesc(Orders::getCreateTime)
                .last("LIMIT 10");
        List<Orders> orders = ordersMapper.selectList(wrapper);
        if (orders.isEmpty()) {
            return "该用户暂无订单记录";
        }
        StringBuilder sb = new StringBuilder("【最近订单】\n");
        for (Orders o : orders) {
            String statusLabel = switch (o.getStatus()) {
                case 10 -> "待付款";
                case 20 -> "制作中";
                case 30 -> "配送中";
                case 40 -> "已完成";
                case 50 -> "已取消";
                default -> "未知(" + o.getStatus() + ")";
            };
            sb.append(String.format("· 订单号：%s | 状态：%s | 金额：%s元 | 时间：%s\n",
                    o.getOrderNo(), statusLabel, o.getTotalAmount(),
                    o.getCreateTime() != null ? o.getCreateTime().toLocalDate().toString() : "未知"));
        }
        return sb.toString();
    }

    @Tool(description = "根据订单号查询订单详情，包含收货地址、商品明细、物流状态。参数：订单号")
    public String queryOrderDetail(@ToolParam(description = "订单号") String orderNo) {
        log.info("[Tool] queryOrderDetail: orderNo={}", orderNo);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Orders::getOrderNo, orderNo).last("LIMIT 1");
        Orders order = ordersMapper.selectOne(wrapper);
        if (order == null) {
            return "未找到订单号：" + orderNo;
        }
        String statusLabel = switch (order.getStatus()) {
            case 10 -> "待付款";
            case 20 -> "制作中";
            case 30 -> "配送中";
            case 40 -> "已完成";
            case 50 -> "已取消";
            default -> "未知(" + order.getStatus() + ")";
        };
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("【订单详情】\n订单号：%s\n状态：%s\n金额：%s元\n下单时间：%s\n",
                order.getOrderNo(), statusLabel, order.getTotalAmount(),
                order.getCreateTime() != null ? order.getCreateTime().toString() : "未知"));
        sb.append(String.format("收货人：%s %s\n地址：%s%s%s%s\n",
                order.getReceiveName(), order.getReceivePhone(),
                order.getReceiveProvince(), order.getReceiveCity(),
                order.getReceiveDistrict(), order.getReceiveDetail()));
        if (order.getLogisticsCompany() != null) {
            sb.append(String.format("物流公司：%s\n快递单号：%s\n",
                    order.getLogisticsCompany(), order.getLogisticsTrackingNo()));
        }
        LambdaQueryWrapper<OrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(OrderItem::getOrderId, order.getId());
        List<OrderItem> items = orderItemMapper.selectList(itemWrapper);
        if (!items.isEmpty()) {
            sb.append("【商品明细】\n");
            for (OrderItem item : items) {
                sb.append(String.format("· %s x%s = %s元\n",
                        item.getGoodsName(), item.getQuantity(), item.getSubtotal()));
            }
        }
        return sb.toString();
    }

    // ======================== 评价查询工具 ========================

    @Tool(description = "根据菜品ID查询该菜品的评价统计，包括平均评分、评价数量、好评率。参数：菜品ID（数字）")
    public String queryGoodsReview(@ToolParam(description = "菜品ID") Long goodsId) {
        log.info("[Tool] queryGoodsReview: goodsId={}", goodsId);
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            return "未找到该菜品";
        }
        Double avgRating = reviewMapper.selectAvgRatingByGoodsId(goodsId);
        Integer totalCount = reviewMapper.selectCountByGoodsId(goodsId);
        Integer positiveCount = reviewMapper.selectCountPositiveByGoodsId(goodsId);
        if (totalCount == null || totalCount == 0) {
            return String.format("【%s】暂无评价", goods.getName());
        }
        double positiveRate = positiveCount != null ? (positiveCount * 100.0 / totalCount) : 0;
        return String.format("【%s】平均评分：%.1f分，共%s条评价，好评率：%.0f%%",
                goods.getName(),
                avgRating != null ? avgRating : 0,
                totalCount,
                positiveRate);
    }

    // ======================== 下单工具 ========================

    @Tool(description = "获取当前登录用户的所有收货地址列表，用于下单时选择配送地址。userId 由后端自动注入，LLM 不要传此参数。")
    public String prepareOrder(@ToolParam(description = "当前登录用户ID，由后端注入") Long userId) {
        log.info("[Tool] prepareOrder: userId={}", userId);
        if (userId == null) {
            return "用户未登录，无法下单";
        }
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId);
        List<UserAddress> addresses = userAddressMapper.selectList(wrapper);
        if (addresses.isEmpty()) {
            return "您还没有收货地址，请先在个人中心添加地址";
        }
        StringBuilder sb = new StringBuilder("【您的收货地址】\n");
        int defaultIndex = -1;
        for (int i = 0; i < addresses.size(); i++) {
            UserAddress addr = addresses.get(i);
            boolean isDefault = Integer.valueOf(1).equals(addr.getIsDefault());
            sb.append(String.format("%d. %s %s %s%s%s%s%s\n",
                    i + 1,
                    addr.getName(), addr.getPhone(),
                    addr.getProvince(), addr.getCity(),
                    addr.getDistrict(), addr.getDetail(),
                    isDefault ? "【默认】" : ""));
            if (isDefault) {
                defaultIndex = i + 1;
            }
        }
        if (defaultIndex > 0) {
            sb.append(String.format("\n[系统提示] 用户有默认地址（序号%d）。如果用户说「用默认地址」或未指定地址，直接调用 createOrder，无需再问地址。如果用户指定了其他序号，询问用户是否确认使用该地址后再调 createOrder。", defaultIndex));
        } else {
            sb.append("\n[系统提示] 用户没有默认地址，必须让用户选择一个地址后再调 createOrder。");
        }
        return sb.toString();
    }

    @Tool(description = "执行下单。调用前必须先通过 prepareOrder 获取地址、通过 queryGoodsInfo 查询价格，并将订单详情展示给用户确认。参数：菜品名称、数量（默认1）。地址自动使用用户的默认地址，无需传地址参数。userId 由后端自动注入。**禁止在未展示订单详情给用户确认的情况下直接调用此工具。**")
    public String createOrder(
            @ToolParam(description = "当前登录用户ID，由后端注入") Long userId,
            @ToolParam(description = "菜品名称，如：叉烧饭") String goodsName,
            @ToolParam(description = "购买数量，默认为1") Integer quantity) {
        log.info("[Tool] createOrder: userId={}, goodsName={}, quantity={}", userId, goodsName, quantity);
        if (userId == null) {
            return "用户未登录，无法下单";
        }
        if (quantity == null || quantity < 1) quantity = 1;

        LambdaQueryWrapper<Goods> goodsWrapper = new LambdaQueryWrapper<>();
        goodsWrapper.like(Goods::getName, goodsName).eq(Goods::getDeleted, 0).last("LIMIT 1");
        Goods goods = goodsMapper.selectOne(goodsWrapper);
        if (goods == null) {
            return "未找到菜品：" + goodsName + "，请确认菜品名称";
        }
        if (!Integer.valueOf(1).equals(goods.getStatus())) {
            return "【" + goods.getName() + "】已下架，无法下单";
        }
        if (goods.getStock() == null || goods.getStock() < quantity) {
            return "【" + goods.getName() + "】库存不足，当前库存：" + (goods.getStock() != null ? goods.getStock() : 0);
        }

        // 自动获取用户默认地址，无需 LLM 传地址参数
        LambdaQueryWrapper<UserAddress> addrWrapper = new LambdaQueryWrapper<>();
        addrWrapper.eq(UserAddress::getUserId, userId);
        List<UserAddress> addresses = userAddressMapper.selectList(addrWrapper);
        if (addresses.isEmpty()) {
            return "您还没有收货地址，请先在个人中心添加地址";
        }
        UserAddress selectedAddress = addresses.stream()
                .filter(a -> Integer.valueOf(1).equals(a.getIsDefault()))
                .findFirst()
                .orElse(addresses.get(0));

        BigDecimal price = goods.getPromotionPrice() != null ? goods.getPromotionPrice() : goods.getOriginPrice();
        BigDecimal totalAmount = price.multiply(BigDecimal.valueOf(quantity));

        // 余额前置校验，避免进入事务后再回滚
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "用户不存在，请重新登录";
        }
        BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        if (balance.compareTo(totalAmount) < 0) {
            return String.format("❌ 余额不足，无法下单。\n当前余额：%.2f元\n订单金额：%.2f元\n还差：%.2f元\n请充值后再试，或选择其他支付方式。",
                    balance, totalAmount, totalAmount.subtract(balance));
        }

        UserOrderCreateVO vo = new UserOrderCreateVO();
        vo.setAddressId(selectedAddress.getId());
        vo.setBuyNowGoodsId(goods.getId());
        vo.setBuyNowQuantity(quantity);
        vo.setPayMethod("wallet");

        try {
            Long orderId = ordersService.createOrder(userId, vo);
            // 重新查询获取业务订单号（orderNo），而非内部 ID
            Orders createdOrder = ordersMapper.selectById(orderId);
            String orderNo = createdOrder != null ? createdOrder.getOrderNo() : String.valueOf(orderId);
            return String.format("✅ 下单成功！\n订单号：%s\n菜品：%s x%d\n金额：%.2f元\n配送地址：%s %s %s %s %s %s\n预计30分钟内送达 🔥",
                    orderNo, goods.getName(), quantity, totalAmount,
                    selectedAddress.getName(), selectedAddress.getPhone(),
                    selectedAddress.getProvince(), selectedAddress.getCity(),
                    selectedAddress.getDistrict(), selectedAddress.getDetail());
        } catch (CustomException e) {
            return "下单失败：" + e.getMessage();
        } catch (Exception e) {
            log.error("[Tool] createOrder 异常", e);
            return "下单失败，请稍后重试或联系客服";
        }
    }

    // ======================== 取消订单工具 ========================

    @Tool(description = "取消当前登录用户的订单。只能取消「待付款」状态的订单。参数：订单号。userId 由后端自动注入。")
    public String cancelOrder(
            @ToolParam(description = "当前登录用户ID，由后端注入") Long userId,
            @ToolParam(description = "订单号") String orderNo) {
        log.info("[Tool] cancelOrder: userId={}, orderNo={}", userId, orderNo);
        if (userId == null) {
            return "用户未登录，无法操作";
        }

        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Orders::getOrderNo, orderNo).last("LIMIT 1");
        Orders order = ordersMapper.selectOne(wrapper);
        if (order == null) {
            return "未找到订单号：" + orderNo;
        }
        if (!order.getUserId().equals(userId)) {
            return "该订单不属于当前用户，无法操作";
        }
        if (!Integer.valueOf(10).equals(order.getStatus())) {
            String statusLabel = switch (order.getStatus()) {
                case 10 -> "待付款";
                case 20 -> "制作中";
                case 30 -> "配送中";
                case 40 -> "已完成";
                case 50 -> "已取消";
                default -> "未知";
            };
            return String.format("订单当前状态为【%s】，只有「待付款」状态的订单才能取消", statusLabel);
        }

        try {
            ordersService.cancelOrder(order.getId(), userId);
            return "✅ 订单 " + orderNo + " 已成功取消";
        } catch (Exception e) {
            log.error("[Tool] cancelOrder 异常", e);
            return "取消订单失败，请稍后重试或联系客服";
        }
    }
}
