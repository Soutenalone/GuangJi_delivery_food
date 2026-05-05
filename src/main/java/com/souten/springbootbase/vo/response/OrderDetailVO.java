package com.souten.springbootbase.vo.response;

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
    private String status;
    private String statusText;
    private String remark;
    private Long addressId;
    private String recipientName;
    private String recipientPhone;
    private String recipientAddress;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<OrderItemVO> items;
}
