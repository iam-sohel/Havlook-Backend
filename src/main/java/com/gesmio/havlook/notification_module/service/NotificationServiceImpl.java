package com.gesmio.havlook.notification_module.service;

import com.gesmio.havlook.notification_module.dto.NotificationResponseDTO;
import com.gesmio.havlook.notification_module.entity.Notification;
import com.gesmio.havlook.notification_module.entity.NotificationType;
import com.gesmio.havlook.notification_module.repository.NotificationRepository;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.notification_module.exceptions.NotificationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationStreamService notificationStreamService;

    @Override
    public Page<NotificationResponseDTO> getNotifications(Long userId, boolean unreadOnly, Pageable pageable) {
        validateUserId(userId);
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadFalse(userId, pageable)
                : notificationRepository.findByUserId(userId, pageable);
        return page.map(this::toDto);
    }

    @Override
    public long getUnreadCount(Long userId) {
        validateUserId(userId);
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public NotificationResponseDTO markAsRead(Long userId, Long notificationId) {
        validateIds(userId, notificationId);
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }
        return toDto(notification);
    }

    @Override
    @Transactional
    public long markAllAsRead(Long userId) {
        validateUserId(userId);
        // Bulk update keeps this operation efficient for large notification histories.
        return notificationRepository.markAllAsRead(userId, LocalDateTime.now());
    }

    @Override
    @Transactional
    public void deleteNotification(Long userId, Long notificationId) {
        validateIds(userId, notificationId);
        if (notificationRepository.deleteByIdAndUserId(notificationId, userId) == 0) {
            throw new NotificationNotFoundException("Notification not found");
        }
    }

    @Override
    @Transactional
    public void deleteAllRead(Long userId) {
        validateUserId(userId);
        notificationRepository.deleteByUserIdAndReadTrue(userId);
    }

    @Override
    @Transactional
    public void createNotification(Long userId, String title, String message,
                                   NotificationType type, String referenceType,
                                   Long referenceId, String idempotencyKey) {
        validateUserId(userId);
        if (title == null || title.isBlank() || message == null || message.isBlank() || type == null) {
            throw new IllegalArgumentException("Notification title, message and type are required");
        }
        if (idempotencyKey != null && notificationRepository.existsByIdempotencyKey(idempotencyKey)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification owner not found"));

        Notification notification = Notification.builder()
                .user(user)
                .title(title.trim())
                .message(message.trim())
                .type(type)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .idempotencyKey(idempotencyKey)
                .build();
        Notification saved = notificationRepository.save(notification);
        NotificationResponseDTO response = toDto(saved);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificationStreamService.publish(userId, response);
                }
            });
        } else {
            notificationStreamService.publish(userId, response);
        }
    }

    private NotificationResponseDTO toDto(Notification notification) {
        return NotificationResponseDTO.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId())
                .read(notification.isRead())
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .build();
    }

    private void validateUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Authenticated user ID is required");
        }
    }

    private void validateIds(Long userId, Long notificationId) {
        validateUserId(userId);
        if (notificationId == null || notificationId <= 0) {
            throw new IllegalArgumentException("Valid notification ID is required");
        }
    }
}
