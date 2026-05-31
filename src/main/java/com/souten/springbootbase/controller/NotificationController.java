package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.Notification;
import com.souten.springbootbase.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.annotation.Resource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private static final Map<String, SseEmitter> SSE_EMITTERS = new ConcurrentHashMap<>();

    @Resource
    private NotificationService notificationService;

    @GetMapping("/my")
    public Result getMyNotifications(@RequestAttribute("userId") Long userId,
                                     @RequestAttribute(value = "userType", required = false) Integer userType,
                                     @RequestParam(defaultValue = "1") Integer pageNum,
                                     @RequestParam(defaultValue = "10") Integer pageSize) {
        int receiverType = (userType != null && userType == 1) ? 1 : 0;
        Page<Notification> page = notificationService.getMyNotifications(userId, receiverType, pageNum, pageSize);
        return Result.success(Map.of(
                "list", page.getRecords(),
                "total", page.getTotal()
        ));
    }

    @GetMapping("/unread-count")
    public Result getUnreadCount(@RequestAttribute("userId") Long userId,
                                 @RequestAttribute(value = "userType", required = false) Integer userType) {
        int receiverType = (userType != null && userType == 1) ? 1 : 0;
        Long count = notificationService.getUnreadCount(userId, receiverType);
        return Result.success(Map.of("count", count));
    }

    @PostMapping("/{id}/read")
    public Result markAsRead(@PathVariable Long id,
                             @RequestAttribute("userId") Long userId) {
        notificationService.markAsRead(id, userId);
        return Result.success();
    }

    @PostMapping("/read-all")
    public Result markAllAsRead(@RequestAttribute("userId") Long userId,
                                @RequestAttribute(value = "userType", required = false) Integer userType) {
        int receiverType = (userType != null && userType == 1) ? 1 : 0;
        notificationService.markAllAsRead(userId, receiverType);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result deleteNotification(@PathVariable Long id,
                                     @RequestAttribute("userId") Long userId) {
        notificationService.deleteNotification(id, userId);
        return Result.success();
    }

    @PostMapping("/send")
    @PreAuthorize("hasAuthority('notification:send')")
    public Result sendNotification(@RequestAttribute("userId") Long senderId,
                                   @RequestParam Long receiverId,
                                   @RequestParam Integer receiverType,
                                   @RequestParam String title,
                                   @RequestParam String content,
                                   @RequestParam(required = false, defaultValue = "0") Integer type) {
        notificationService.sendNotification(senderId, 1, receiverId, receiverType, title, content, type);
        return Result.success();
    }

    @PostMapping("/batch-send")
    @PreAuthorize("hasAuthority('notification:send')")
    public Result batchSendNotification(@RequestAttribute("userId") Long senderId,
                                        @RequestParam Integer receiverType,
                                        @RequestParam String title,
                                        @RequestParam String content,
                                        @RequestParam(required = false, defaultValue = "0") Integer type) {
        notificationService.batchSendNotification(senderId, 1, receiverType, title, content, type);
        return Result.success();
    }

    @GetMapping("/sse/connect")
    public SseEmitter connect(@RequestAttribute("userId") Long userId,
                              @RequestAttribute(value = "userType", required = false) Integer userType) {
        int receiverType = (userType != null && userType == 1) ? 1 : 0;
        String key = userId + ":" + receiverType;

        SseEmitter existing = SSE_EMITTERS.get(key);
        if (existing != null) {
            try {
                existing.complete();
            } catch (Exception e) {
                log.debug("关闭旧 SSE 连接: key={}", key);
            }
            SSE_EMITTERS.remove(key);
        }

        SseEmitter emitter = new SseEmitter(60000L);
        SSE_EMITTERS.put(key, emitter);

        emitter.onCompletion(() -> SSE_EMITTERS.remove(key));
        emitter.onTimeout(() -> SSE_EMITTERS.remove(key));
        emitter.onError((e) -> SSE_EMITTERS.remove(key));

        log.info("SSE 连接建立: userId={}, receiverType={}", userId, receiverType);
        return emitter;
    }

    public static void pushNotification(Long userId, Integer receiverType, String title, String content) {
        String key = userId + ":" + receiverType;
        SseEmitter emitter = SSE_EMITTERS.get(key);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(Map.of(
                                "title", title,
                                "content", content,
                                "timestamp", System.currentTimeMillis()
                        )));
                log.info("SSE 推送成功: userId={}, receiverType={}, title={}", userId, receiverType, title);
            } catch (Exception e) {
                log.error("SSE 推送失败: key={}", key, e);
                SSE_EMITTERS.remove(key);
            }
        }
    }
}
