package com.souten.springbootbase.vo.response;

import lombok.Data;

@Data
public class UserStatsVO {
    private Integer totalCount;
    private Integer newThisMonth;
    private Integer activeCount;
}
