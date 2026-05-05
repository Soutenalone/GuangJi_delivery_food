package com.souten.springbootbase.vo.response;

import lombok.Data;

@Data
public class BannerVO {
    private Long id;
    private String title;
    private String imageUrl;
    private String linkUrl;
    private Integer sortOrder;
}
