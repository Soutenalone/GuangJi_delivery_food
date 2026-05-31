package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserVO {
    private Long id;
    private String nickname;
    private String email;
    private String phone;
    private String avatar;
    private String memberLevel;
    private BigDecimal totalAmount;
    private Integer orderCount;
    private Integer status;
    private BigDecimal balance;
    private LocalDateTime createTime;
    private String password;
}
