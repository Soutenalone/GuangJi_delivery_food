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

    // 用户优惠券ID（user_coupon 表的 id），null 表示不使用
    private Long couponId;

    // 立即购买模式：商品ID（cartIds 为空时使用）
    private Long buyNowGoodsId;

    // 立即购买模式：购买数量，默认 1
    private Integer buyNowQuantity = 1;
}
