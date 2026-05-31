package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReviewStatsVO {
    private BigDecimal avgRating;
    private Integer totalCount;
    private String goodRate;
    private Integer pendingCount;
}
