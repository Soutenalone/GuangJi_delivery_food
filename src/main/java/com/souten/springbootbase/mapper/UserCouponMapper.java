package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.UserCoupon;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {
}
