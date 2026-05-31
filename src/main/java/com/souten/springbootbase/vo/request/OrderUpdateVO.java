package com.souten.springbootbase.vo.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderUpdateVO {

    private String receiveName;

    private String receivePhone;

    private String receiveProvince;

    private String receiveCity;

    private String receiveDistrict;

    private String receiveDetail;

    private BigDecimal totalAmount;

    private String remark;

    private String logisticsCompany;

    private String logisticsTrackingNo;

    private Integer status;
}
