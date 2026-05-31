package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    /**
     * 统计指定时间范围内的销售总额
     */
    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM \"order\" " +
            "WHERE create_time >= #{start} AND create_time < #{end}")
    BigDecimal sumDailySales(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 统计今日销售总额
     */
    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM \"order\" " +
            "WHERE create_time >= #{start} AND create_time < #{end}")
    BigDecimal sumTodaySales(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 统计指定用户的订单数量
     */
    @Select("SELECT COUNT(*) FROM \"order\" WHERE user_id = #{userId}")
    Integer countByUserId(@Param("userId") Long userId);
}
