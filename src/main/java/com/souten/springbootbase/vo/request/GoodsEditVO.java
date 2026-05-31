package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class GoodsEditVO {

    @NotNull
    private Long id;

    @NotBlank
    private String goodsName;

    private String description;

    @NotNull
    private Long categoryId;

    @NotNull
    private BigDecimal price;

    @NotNull
    private Integer stock;

    private String imageUrl;

    private Integer sortOrder;

    private Integer version;
}
