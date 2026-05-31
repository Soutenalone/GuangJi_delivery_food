package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class GoodsVO {
    private Long id;
    private String goodsCode;
    private String goodsName;
    private String description;
    private Long categoryId;
    private String categoryName;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer monthlySales;
    private String imageUrl;
    private Integer status;
    private Integer isHot;
    private Integer sortOrder;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
