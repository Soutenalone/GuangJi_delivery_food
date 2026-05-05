package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiChatSessionVO {
    private String sessionId;
    private String title;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
