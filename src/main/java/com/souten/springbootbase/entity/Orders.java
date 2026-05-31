package com.souten.springbootbase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("\"order\"")
public class Orders {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_no")
    private String orderNo;

    @TableField("user_id")
    private Long userId;

    @TableField("order_time")
    private LocalDateTime orderTime;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("freight_amount")
    private BigDecimal freightAmount;

    @TableField("discount_amount")
    private BigDecimal discountAmount;

    private Integer status;

    @TableField("pay_status")
    private Integer payStatus;

    @TableField("pay_time")
    private LocalDateTime payTime;

    @TableField("cancel_time")
    private LocalDateTime cancelTime;

    @TableField("ship_time")
    private LocalDateTime shipTime;

    @TableField("finish_time")
    private LocalDateTime finishTime;

    @TableField("receive_name")
    private String receiveName;

    @TableField("receive_phone")
    private String receivePhone;

    @TableField("receive_province")
    private String receiveProvince;

    @TableField("receive_city")
    private String receiveCity;

    @TableField("receive_district")
    private String receiveDistrict;

    @TableField("receive_detail")
    private String receiveDetail;

    @TableField("logistics_company")
    private String logisticsCompany;

    @TableField("logistics_tracking_no")
    private String logisticsTrackingNo;

    @TableField("logistics_status")
    private Integer logisticsStatus;

    @TableField("remark")
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @Version
    private Integer version;
}
