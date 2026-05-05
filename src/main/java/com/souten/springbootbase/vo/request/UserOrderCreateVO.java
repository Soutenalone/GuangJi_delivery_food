package com.souten.springbootbase.vo.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class UserOrderCreateVO {

    @NotNull(message = "地址ID不能为空")
    private Long addressId;

    private String remark;

    private List<Long> cartIds;

    private String payMethod;
}
