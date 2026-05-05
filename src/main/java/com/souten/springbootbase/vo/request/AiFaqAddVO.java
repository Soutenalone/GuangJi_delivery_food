package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

@Data
public class AiFaqAddVO {

    @NotBlank(message = "问题不能为空")
    private String question;

    @NotBlank(message = "答案不能为空")
    private String answer;

    private String category;

    private Integer sortOrder;

    private Integer status;
}
