package com.souten.springbootbase.vo.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private String userName;
    private String phone;
    private BigDecimal totalAmount;
    private Integer status;
    private String statusText;
    private String remark;

    // 收货信息（与 Orders 实体字段名一致，BeanUtils.copyProperties 自动映射）
    private String receiveName;
    private String receivePhone;
    private String receiveProvince;
    private String receiveCity;
    private String receiveDistrict;
    private String receiveDetail;

    // 兼容前端旧字段名
    private String recipientName;
    private String recipientPhone;
    private String recipientProvince;
    private String recipientCity;
    private String recipientDistrict;
    private String recipientDetail;
    private String recipientAddress;

    // 物流信息
    private String logisticsCompany;
    private String logisticsTrackingNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    // 订单项（评价页面需要）
    private List<OrderItemVO> items;
}
