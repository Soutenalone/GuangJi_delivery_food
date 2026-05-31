package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.SseEmitterUTF8;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.vo.response.AiChatMessageVO;
import com.souten.springbootbase.vo.response.AiChatSessionVO;
import com.souten.springbootbase.utils.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private static final Logger log = LoggerFactory.getLogger(AiChatController.class);

    @Resource
    private AiChatService aiChatService;

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void streamChat(@RequestParam String message,
                           @RequestParam(required = false) String sessionId,
                           HttpServletRequest request,
                           HttpServletResponse response) {

        log.info("========== [入口-Controller] streamChat 被调用 ==========");
        log.info("[入口-Controller] 原始参数: message='{}' sessionId='{}'", message, sessionId);
        log.info("[入口-Controller] message长度={} 字符, message字节数(UTF-8)={}",
                message.length(), message.getBytes(StandardCharsets.UTF_8).length);

        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) userId = uid;
        } catch (Exception e) {
            log.warn("[入口-Controller] 获取userId异常: {}", e.getMessage());
        }
        log.info("[入口-Controller] 解析后: userId={}, sessionId={}", userId, sessionId);

        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = null;
            log.info("[入口-Controller] sessionId为空，将创建新会话");
        }

        // 强制设置响应头，确保 UTF-8 编码
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Connection", "keep-alive");

        // 启动异步上下文，设置 5 分钟超时
        jakarta.servlet.AsyncContext asyncContext = request.startAsync();
        asyncContext.setTimeout(300_000);

        try {
            OutputStream os = response.getOutputStream();
            aiChatService.streamChatWithOutputStream(userId, sessionId, message, os);
        } catch (Exception e) {
            log.error("[入口-Controller] SSE流异常: {}", e.getMessage(), e);
        } finally {
            asyncContext.complete();
        }
    }

    @GetMapping("/chat/sessions")
    public Result<List<AiChatSessionVO>> getSessions() {
        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) userId = uid;
        } catch (Exception e) {
        }
        return Result.success(aiChatService.getSessionList(userId));
    }

    @GetMapping("/chat/sessions/{sessionId}/messages")
    public Result<List<AiChatMessageVO>> getSessionMessages(
            @PathVariable String sessionId) {
        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) userId = uid;
        } catch (Exception e) {
        }
        return Result.success(aiChatService.getSessionMessages(userId, sessionId));
    }

    @DeleteMapping("/chat/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable String sessionId) {
        Long userId = 0L;
        try {
            Long uid = UserContext.getUserId();
            if (uid != null) userId = uid;
        } catch (Exception e) {
        }
        aiChatService.deleteSession(userId, sessionId);
        return Result.success();
    }

    @PostMapping("/knowledge/refresh")
    public Result<Void> refreshKnowledge() {
        aiChatService.refreshKnowledgeBase();
        return Result.success();
    }

    @PostMapping("/knowledge/init")
    public Result<Void> initKnowledge() {
        aiChatService.refreshKnowledgeBase();
        return Result.success(null);
    }

}