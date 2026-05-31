package com.souten.springbootbase.vo.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCouponVO {
    private Long id;
    private Long couponId;
    private String name;
    private Integer type;
    private BigDecimal discountValue;
    private BigDecimal minAmount;
    private Integer status;     // 0未使用 1已使用 2已过期
    private LocalDateTime useTime;
    private LocalDateTime endTime;
}
