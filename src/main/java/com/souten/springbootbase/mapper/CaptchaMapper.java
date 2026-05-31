package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.Captcha;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CaptchaMapper extends BaseMapper<Captcha> {
}
