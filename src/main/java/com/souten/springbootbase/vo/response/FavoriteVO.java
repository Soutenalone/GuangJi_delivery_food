package com.souten.springbootbase.vo.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class FavoriteVO {
    private Long id;
    private Long goodsId;
    private String goodsName;
    private BigDecimal price;
    private String imageUrl;
}
