package com.souten.springbootbase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("cart")
public class Cart {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("goods_id")
    private Long goodsId;

    private Integer quantity;

    private Integer checked;

    @TableField("snapshot_price")
    private BigDecimal snapshotPrice;

    @TableField("snapshot_name")
    private String snapshotName;

    @TableField("snapshot_image")
    private String snapshotImage;

    @TableField("selected_specs")
    private String selectedSpecs;

    @TableField("add_time")
    private LocalDateTime addTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
