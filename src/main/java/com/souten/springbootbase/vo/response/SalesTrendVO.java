package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesTrendVO {
    private String date;
    private BigDecimal amount;
}
