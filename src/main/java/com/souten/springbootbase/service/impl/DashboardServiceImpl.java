package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.Goods;
import com.souten.springbootbase.entity.Orders;
import com.souten.springbootbase.entity.Review;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.GoodsMapper;
import com.souten.springbootbase.mapper.OrdersMapper;
import com.souten.springbootbase.mapper.ReviewMapper;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.DashboardService;
import com.souten.springbootbase.vo.response.DashboardStatsVO;
import com.souten.springbootbase.vo.response.OrderVO;
import com.souten.springbootbase.vo.response.SalesRankVO;
import com.souten.springbootbase.vo.response.SalesTrendVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 仪表盘 Service 实现
 * 优化：使用 SQL 聚合函数替代内存遍历，添加逻辑删除过滤
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);

    @Resource
    private OrdersMapper ordersMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private ReviewMapper reviewMapper;

    @Override
    public DashboardStatsVO getStats() {
        DashboardStatsVO stats = new DashboardStatsVO();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);

        // 今日订单数（带逻辑删除过滤）
        LambdaQueryWrapper<Orders> orderWrapper = new LambdaQueryWrapper<>();
        orderWrapper.ge(Orders::getCreateTime, todayStart);
        orderWrapper.lt(Orders::getCreateTime, todayEnd);
        orderWrapper.eq(Orders::getDeleted, 0);
        stats.setTodayOrderCount(Math.toIntExact(ordersMapper.selectCount(orderWrapper)));

        // 今日销售额 — 使用 SQL SUM 替代内存遍历
        BigDecimal todaySales = ordersMapper.sumTodaySales(todayStart, todayEnd);
        stats.setTodaySales(todaySales != null ? todaySales : BigDecimal.ZERO);

        // 新增用户数（带逻辑删除过滤）
        LambdaQueryWrapper<User> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.ge(User::getCreateTime, todayStart);
        userWrapper.lt(User::getCreateTime, todayEnd);
        userWrapper.eq(User::getDeleted, 0);
        stats.setNewUserCount(Math.toIntExact(userMapper.selectCount(userWrapper)));

        // 好评率 — 使用 SQL COUNT 替代全表加载
        Long totalReviews = reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getDeleted, 0));
        if (totalReviews == 0) {
            stats.setPositiveRate(BigDecimal.ZERO);
        } else {
            Long positiveReviews = reviewMapper.selectCount(
                    new LambdaQueryWrapper<Review>()
                            .eq(Review::getDeleted, 0)
                            .ge(Review::getRating, 4));
            BigDecimal positiveRate = new BigDecimal(positiveReviews)
                    .multiply(new BigDecimal(100))
                    .divide(new BigDecimal(totalReviews), 2, RoundingMode.HALF_UP);
            stats.setPositiveRate(positiveRate);
        }

        log.info("仪表盘统计: todayOrders={}, todaySales={}, newUsers={}, positiveRate={}",
                stats.getTodayOrderCount(), stats.getTodaySales(), stats.getNewUserCount(), stats.getPositiveRate());
        return stats;
    }

    @Override
    public List<SalesTrendVO> getSalesTrend() {
        List<SalesTrendVO> trendList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);

            BigDecimal dailySales = ordersMapper.sumDailySales(dayStart, dayEnd);

            SalesTrendVO trend = new SalesTrendVO();
            trend.setDate(date.format(formatter));
            trend.setAmount(dailySales != null ? dailySales : BigDecimal.ZERO);
            trendList.add(trend);
        }

        return trendList;
    }

    @Override
    public List<SalesRankVO> getSalesRank() {
        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByDesc(Goods::getMonthlySales);
        queryWrapper.last("LIMIT 5");

        List<Goods> goodsList = goodsMapper.selectList(queryWrapper);

        return goodsList.stream()
                .map(goods -> {
                    SalesRankVO rank = new SalesRankVO();
                    rank.setGoodsName(goods.getGoodsName());
                    rank.setSalesCount(goods.getMonthlySales());
                    return rank;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<OrderVO> getRecentOrders() {
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getDeleted, 0);
        queryWrapper.orderByDesc(Orders::getCreateTime);
        queryWrapper.last("LIMIT 5");

        List<Orders> orders = ordersMapper.selectList(queryWrapper);

        return orders.stream()
                .map(order -> {
                    OrderVO vo = new OrderVO();
                    BeanUtils.copyProperties(order, vo);
                    return vo;
                })
                .collect(Collectors.toList());
    }
}
