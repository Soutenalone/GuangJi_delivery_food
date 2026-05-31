package com.souten.springbootbase.vo.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDetailVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private String userName;
    private BigDecimal totalAmount;
    private Integer status;
    private String statusText;
    private String remark;
    private Long addressId;

    // 收货信息（与 Orders 实体一致，BeanUtils.copyProperties 自动映射）
    private String receiveName;
    private String receivePhone;
    private String receiveProvince;
    private String receiveCity;
    private String receiveDistrict;
    private String receiveDetail;

    // 兼容字段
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
    private List<OrderItemVO> items;
}
