package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.AiChatSession;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiChatSessionMapper extends BaseMapper<AiChatSession> {
}
