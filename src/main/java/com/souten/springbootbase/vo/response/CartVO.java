package com.souten.springbootbase.vo.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.math.BigDecimal;

/**
 * 购物车聚合VO（购物车+商品信息）
 */
@Data
public class CartVO {

    private Long id;

    private Long goodsId;

    @JsonAlias({"name"})
    @JsonProperty("name")
    private String goodsName;

    private String spec;

    private BigDecimal price;

    private Integer quantity;

    @JsonAlias({"image"})
    @JsonProperty("image")
    private String imageUrl;
}
