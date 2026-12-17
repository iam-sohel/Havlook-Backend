package com.gesmio.havlook.notification_module.dto;

import com.gesmio.havlook.notification_module.entity.NotificationType;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class NotificationResponseDTO {
    Long id;
    String title;
    String message;
    NotificationType type;
    String referenceType;
    Long referenceId;
    boolean read;
    LocalDateTime createdAt;
    LocalDateTime readAt;
}
