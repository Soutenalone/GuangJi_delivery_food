package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
