package com.gesmio.havlook.notification_module.controller;

import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.notification_module.dto.NotificationResponseDTO;
import com.gesmio.havlook.notification_module.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.gesmio.havlook.notification_module.service.NotificationStreamService;

@RestController
@RequestMapping("/api/v1/customer/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreamService notificationStreamService;

    @GetMapping
    public ResponseEntity<CommonResponseDto<Page<NotificationResponseDTO>>> getNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<NotificationResponseDTO> result = notificationService.getNotifications(
                getUserId(authentication),
                unreadOnly,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return ResponseEntity.ok(new CommonResponseDto<>(true, "Notifications fetched successfully", result));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamNotifications(Authentication authentication) {
        return notificationStreamService.subscribe(getUserId(authentication));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<CommonResponseDto<Long>> getUnreadCount(Authentication authentication) {
        return ResponseEntity.ok(new CommonResponseDto<>(
                true, "Unread notification count fetched successfully",
                notificationService.getUnreadCount(getUserId(authentication))));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<CommonResponseDto<NotificationResponseDTO>> markAsRead(
            Authentication authentication, @PathVariable Long notificationId) {
        return ResponseEntity.ok(new CommonResponseDto<>(
                true, "Notification marked as read",
                notificationService.markAsRead(getUserId(authentication), notificationId)));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<CommonResponseDto<Long>> markAllAsRead(Authentication authentication) {
        return ResponseEntity.ok(new CommonResponseDto<>(
                true, "All notifications marked as read",
                notificationService.markAllAsRead(getUserId(authentication))));
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<CommonResponseDto<Void>> deleteNotification(
            Authentication authentication, @PathVariable Long notificationId) {
        notificationService.deleteNotification(getUserId(authentication), notificationId);
        return ResponseEntity.ok(new CommonResponseDto<>(true, "Notification deleted successfully", null));
    }

    @DeleteMapping("/read")
    public ResponseEntity<CommonResponseDto<Void>> deleteAllRead(Authentication authentication) {
        notificationService.deleteAllRead(getUserId(authentication));
        return ResponseEntity.ok(new CommonResponseDto<>(true, "Read notifications deleted successfully", null));
    }

    private Long getUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)
                || userDetails.getUserId() == null) {
            throw new IllegalStateException("Authenticated customer is required");
        }
        return userDetails.getUserId();
    }
}
