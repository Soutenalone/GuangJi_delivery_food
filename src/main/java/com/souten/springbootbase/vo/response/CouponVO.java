package com.souten.springbootbase.vo.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponVO {
    private Long id;
    private String name;
    private Integer type;           // 1满减 2折扣
    private BigDecimal discountValue;
    private BigDecimal minAmount;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    // 用户是否已领取
    private Boolean claimed;
    // 是否可用（未使用、未过期、已领取）
    private Boolean available;
}
