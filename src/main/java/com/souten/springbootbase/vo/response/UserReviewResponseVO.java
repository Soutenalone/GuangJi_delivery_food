package com.souten.springbootbase.vo.response;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserReviewResponseVO {
    private Long id;
    private Long orderId;
    private Long goodsId;
    private String goodsName;
    private String goodsImage;
    private Integer rating;
    private String content;
    private String images;
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
