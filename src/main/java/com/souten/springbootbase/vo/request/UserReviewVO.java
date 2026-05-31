package com.souten.springbootbase.vo.request;

import lombok.Data;

@Data
public class UserReviewVO {
    private Long orderId;
    private Long goodsId;
    private String goodsName;
    private String goodsImage;
    private Integer rating;
    private String content;
    private String images;
}
