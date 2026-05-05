package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.AiChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiChatMessageMapper extends BaseMapper<AiChatMessage> {
}
