package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class GoodsBatchStatusVO {

    @NotEmpty
    private List<Long> ids;

    @NotNull
    private Integer status;
}
