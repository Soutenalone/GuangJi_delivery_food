package com.souten.springbootbase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("goods")
public class Goods {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("name")
    private String goodsName;

    @TableField("image")
    private String imageUrl;

    @TableField("images")
    private String images;

    @TableField("category_id")
    private Long categoryId;

    @TableField("origin_price")
    private BigDecimal price;

    @TableField("promotion_price")
    private BigDecimal promotionPrice;

    @TableField("has_promotion")
    private Integer hasPromotion;

    @TableField("stock")
    private Integer stock;

    @TableField("sales_count")
    private Integer monthlySales;

    @TableField("min_purchase")
    private Integer minPurchase;

    @TableField("max_purchase")
    private Integer maxPurchase;

    @TableField("activity_id")
    private String activityId;

    @TableField("spec_template_id")
    private Integer specTemplateId;

    @TableField("detail")
    private String description;

    @TableField("status")
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
