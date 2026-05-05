package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.util.List;

@Data
public class PageVO {
    private List list;
    private Long total;
}
