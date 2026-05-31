package com.souten.springbootbase.vo.response;

import lombok.Data;

@Data
public class CategoryVO {
    private Long id;
    private String categoryName;
    private String icon;
    private Integer sortOrder;
    private Integer status;
}
