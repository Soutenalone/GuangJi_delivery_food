package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.AiChatMessage;
import com.souten.springbootbase.entity.AiChatSession;
import com.souten.springbootbase.mapper.AiChatMessageMapper;
import com.souten.springbootbase.mapper.AiChatSessionMapper;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.service.impl.AiChatServiceImpl;
import com.souten.springbootbase.utils.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI 聊天 Controller
 */
@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private static final Logger log = LoggerFactory.getLogger(AiChatController.class);

    @Resource
    private ChatClient chatClient;

    @Resource
    private AiChatServiceImpl aiChatServiceImpl;

    @Resource
    private AiChatService aiChatService;

    @Resource
    private AiChatSessionMapper aiChatSessionMapper;

    @Resource
    private AiChatMessageMapper aiChatMessageMapper;

    /**
     * 流式聊天（SSE）
     * 参数：message（必填）、sessionId（可选）
     */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(
            @RequestParam String message,
            @RequestParam(required = false) String sessionId) {

        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) {
                userId = uid;
            }
        } catch (Exception e) {
            log.debug("未登录游客模式，userId=0");
        }

        // 创建或获取会话
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = UUID.randomUUID().toString().replace("-", "");
            AiChatSession session = new AiChatSession();
            session.setSessionId(sessionId);
            session.setUserId(userId);
            String title = message.length() > 20 ? message.substring(0, 20) + "..." : message;
            session.setTitle(title);
            aiChatSessionMapper.insert(session);
            log.info("创建新会话: sessionId={}, userId={}", sessionId, userId);
        } else {
            // 按 session_id 字段查询
            LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AiChatSession::getSessionId, sessionId);
            AiChatSession session = aiChatSessionMapper.selectOne(queryWrapper);
            if (session != null) {
                session.setUpdateTime(LocalDateTime.now());
                aiChatSessionMapper.updateById(session);
            }
        }

        // 保存用户消息
        saveMessage(sessionId, "user", message);

        final String finalSessionId = sessionId;
        SseEmitter emitter = new SseEmitter(60_000L);
        AtomicReference<StringBuilder> fullResponseRef = new AtomicReference<>(new StringBuilder());

        try {
            // 注入知识库上下文到用户消息
            String knowledgeContext = aiChatServiceImpl.getKnowledgeContext(message);
            String enrichedMessage = message + knowledgeContext;

            Flux<String> responseFlux = chatClient.prompt()
                    .user(enrichedMessage)
                    .stream()
                    .content();

            responseFlux.subscribe(
                    chunk -> {
                        try {
                            fullResponseRef.get().append(chunk);
                            emitter.send(SseEmitter.event().data(chunk));
                        } catch (IOException e) {
                            log.error("SSE 发送失败", e);
                            emitter.completeWithError(e);
                        }
                    },
                    error -> {
                        log.error("AI 响应流错误", error);
                        emitter.completeWithError(error);
                    },
                    () -> {
                        String aiContent = fullResponseRef.get().toString();
                        if (!aiContent.isEmpty()) {
                            saveMessage(finalSessionId, "assistant", aiContent);
                        }
                        emitter.complete();
                        log.info("流式聊天完成: sessionId={}, length={}", finalSessionId, aiContent.length());
                    }
            );
        } catch (Exception e) {
            log.error("启动流式聊天失败", e);
            emitter.completeWithError(e);
        }

        return emitter;
    }

    /**
     * 获取当前用户会话列表
     */
    @GetMapping("/chat/sessions")
    public Result<List<com.souten.springbootbase.vo.response.AiChatSessionVO>> getSessions() {
        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) {
                userId = uid;
            }
        } catch (Exception e) {
            log.debug("未登录游客模式，userId=0");
        }
        return Result.success(aiChatService.getSessionList(userId));
    }

    /**
     * 获取会话消息历史
     */
    @GetMapping("/chat/sessions/{sessionId}/messages")
    public Result<List<com.souten.springbootbase.vo.response.AiChatMessageVO>> getSessionMessages(
            @PathVariable String sessionId) {
        return Result.success(aiChatService.getSessionMessages(sessionId));
    }

    /**
     * 删除会话及其消息
     */
    @DeleteMapping("/chat/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable String sessionId) {
        aiChatService.deleteSession(sessionId);
        log.info("删除会话: sessionId={}", sessionId);
        return Result.success();
    }

    private void saveMessage(String sessionId, String role, String content) {
        AiChatMessage chatMessage = new AiChatMessage();
        chatMessage.setSessionId(sessionId);
        chatMessage.setRole(role);
        chatMessage.setContent(content);
        aiChatMessageMapper.insert(chatMessage);
    }
}
