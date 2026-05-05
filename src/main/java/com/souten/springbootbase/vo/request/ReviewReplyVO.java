package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

@Data
public class ReviewReplyVO {

    @NotBlank
    private String reply;
}
