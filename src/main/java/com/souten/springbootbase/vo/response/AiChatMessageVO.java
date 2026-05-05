package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiChatMessageVO {
    private Long id;
    private String sessionId;
    private String role;
    private String content;
    private LocalDateTime createTime;
}
