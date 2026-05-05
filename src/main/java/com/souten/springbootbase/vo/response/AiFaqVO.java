package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiFaqVO {
    private Long id;
    private String question;
    private String answer;
    private String category;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
