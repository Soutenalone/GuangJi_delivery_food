package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.Notification;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.NotificationMapper;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Resource
    private NotificationMapper notificationMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private AdminMapper adminMapper;

    @Override
    public Page<Notification> getMyNotifications(Long userId, Integer receiverType, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Notification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notification::getReceiverId, userId)
                .eq(Notification::getReceiverType, receiverType)
                .eq(Notification::getDeleted, 0)
                .orderByDesc(Notification::getCreateTime);
        return notificationMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);
    }

    @Override
    public Long getUnreadCount(Long userId, Integer receiverType) {
        LambdaQueryWrapper<Notification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notification::getReceiverId, userId)
                .eq(Notification::getReceiverType, receiverType)
                .eq(Notification::getIsRead, 0)
                .eq(Notification::getDeleted, 0);
        return notificationMapper.selectCount(queryWrapper);
    }

    @Override
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification != null && notification.getReceiverId().equals(userId)) {
            notification.setIsRead(1);
            notification.setReadTime(LocalDateTime.now());
            notificationMapper.updateById(notification);
            log.info("标记消息已读: notificationId={}, userId={}", notificationId, userId);
        }
    }

    @Override
    public void markAllAsRead(Long userId, Integer receiverType) {
        LambdaQueryWrapper<Notification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notification::getReceiverId, userId)
                .eq(Notification::getReceiverType, receiverType)
                .eq(Notification::getIsRead, 0)
                .eq(Notification::getDeleted, 0);
        List<Notification> list = notificationMapper.selectList(queryWrapper);
        for (Notification n : list) {
            n.setIsRead(1);
            n.setReadTime(LocalDateTime.now());
            notificationMapper.updateById(n);
        }
        log.info("全部标记已读: userId={}, receiverType={}, count={}", userId, receiverType, list.size());
    }

    @Override
    public void sendNotification(Long senderId, Integer senderType, Long receiverId, Integer receiverType, String title, String content, Integer type) {
        Notification notification = new Notification();
        notification.setSenderId(senderId);
        notification.setSenderType(senderType);
        notification.setReceiverId(receiverId);
        notification.setReceiverType(receiverType);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type != null ? type : 0);
        notification.setIsRead(0);
        notification.setStatus(1);
        notification.setDeleted(0);
        notificationMapper.insert(notification);
        log.info("发送消息: senderId={}, receiverId={}, title={}", senderId, receiverId, title);
    }

    @Override
    public void batchSendNotification(Long senderId, Integer senderType, Integer receiverType, String title, String content, Integer type) {
        if (receiverType == 0) {
            List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
            for (User user : users) {
                sendNotification(senderId, senderType, user.getId(), 0, title, content, type);
            }
        } else if (receiverType == 1) {
            List<Admin> admins = adminMapper.selectList(new LambdaQueryWrapper<Admin>().eq(Admin::getStatus, 1));
            for (Admin admin : admins) {
                sendNotification(senderId, senderType, admin.getId(), 1, title, content, type);
            }
        }
        log.info("批量发送消息: senderId={}, receiverType={}, title={}", senderId, receiverType, title);
    }

    @Override
    public void deleteNotification(Long notificationId, Long userId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification != null && notification.getReceiverId().equals(userId)) {
            notificationMapper.deleteById(notificationId);
            log.info("删除消息: notificationId={}, userId={}", notificationId, userId);
        }
    }
}
