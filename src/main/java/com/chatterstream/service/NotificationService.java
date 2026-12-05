package com.chatterstream.service;

import com.chatterstream.dao.NotificationDao;
import com.chatterstream.model.Notification;

import java.util.List;

/**
 * Business logic for user notifications.
 */
public class NotificationService {
    private final NotificationDao notificationDao;

    public NotificationService(NotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    public List<Notification> getNotifications(long userId, int limit) {
        return notificationDao.findByRecipientId(userId, limit);
    }

    public int getUnreadCount(long userId) {
        return notificationDao.countUnread(userId);
    }

    public void markAsRead(long notificationId, long userId) {
        notificationDao.markAsRead(notificationId, userId);
    }

    public void markAllAsRead(long userId) {
        notificationDao.markAllAsRead(userId);
    }
}
