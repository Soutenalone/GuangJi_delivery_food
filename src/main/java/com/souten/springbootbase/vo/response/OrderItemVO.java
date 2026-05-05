package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemVO {
    private Long id;
    private Long goodsId;
    private String goodsName;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;
}
