package com.gesmio.havlook.notification_module.service;

import com.gesmio.havlook.notification_module.dto.NotificationResponseDTO;
import com.gesmio.havlook.notification_module.entity.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    Page<NotificationResponseDTO> getNotifications(Long userId, boolean unreadOnly, Pageable pageable);

    long getUnreadCount(Long userId);

    NotificationResponseDTO markAsRead(Long userId, Long notificationId);

    long markAllAsRead(Long userId);

    void deleteNotification(Long userId, Long notificationId);

    void deleteAllRead(Long userId);

    void createNotification(Long userId, String title, String message,
                            NotificationType type, String referenceType,
                            Long referenceId, String idempotencyKey);
}
