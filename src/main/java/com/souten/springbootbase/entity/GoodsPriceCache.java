package com.souten.springbootbase.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * JVM 内存中的菜品实时价格缓存对象。
 * 仅存储已上架、未删除菜品的名称和实时价格。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoodsPriceCache implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 菜品名称（实时） */
    private String name;

    /** 原价（实时） */
    private BigDecimal originPrice;

    /** 促销价（实时，可能为 null） */
    private BigDecimal promotionPrice;

    /** 是否热销 */
    private Integer isHot;

    /** 分类名称 */
    private String categoryName;
}
