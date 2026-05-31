package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.Notification;

public interface NotificationService {
    Page<Notification> getMyNotifications(Long userId, Integer receiverType, Integer pageNum, Integer pageSize);
    Long getUnreadCount(Long userId, Integer receiverType);
    void markAsRead(Long notificationId, Long userId);
    void markAllAsRead(Long userId, Integer receiverType);
    void sendNotification(Long senderId, Integer senderType, Long receiverId, Integer receiverType, String title, String content, Integer type);
    void batchSendNotification(Long senderId, Integer senderType, Integer receiverType, String title, String content, Integer type);
    void deleteNotification(Long notificationId, Long userId);
}
