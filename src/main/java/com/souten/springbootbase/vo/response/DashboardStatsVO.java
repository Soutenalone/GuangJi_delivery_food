package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardStatsVO {
    private Integer todayOrderCount;
    private BigDecimal todaySales;
    private Integer newUserCount;
    private BigDecimal positiveRate;
}
