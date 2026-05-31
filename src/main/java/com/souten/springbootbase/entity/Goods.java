package com.souten.springbootbase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("goods")
public class Goods {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("goods_code")
    private String goodsCode;

    private String name;

    private String image;

    private String images;

    @TableField("category_id")
    private Long categoryId;

    @TableField("origin_price")
    private BigDecimal originPrice;

    @TableField("promotion_price")
    private BigDecimal promotionPrice;

    @TableField("has_promotion")
    private Integer hasPromotion;

    private Integer stock;

    @TableField("sales_count")
    private Integer salesCount;

    @TableField("min_purchase")
    private Integer minPurchase;

    @TableField("max_purchase")
    private Integer maxPurchase;

    @TableField("activity_id")
    private String activityId;

    @TableField("spec_template_id")
    private Integer specTemplateId;

    private String detail;

    @TableField("sort_order")
    private Integer sortOrder;

    private Integer status;

    @TableField("is_hot")
    private Integer isHot;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @Version
    @TableField("version")
    private Integer version;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
