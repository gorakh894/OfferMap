package com.offermap.notification;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.user.User;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
class NotificationService {

    private final NotificationRepository notificationRepository;

    public void notifyUser(User user, String title, String message, String type, String refType, String refId) {
        if (user == null) return;
        notificationRepository.save(Notification.builder()
                .userId(user.getId())
                .title(title)
                .message(message)
                .type(type)
                .referenceType(refType)
                .referenceId(refId)
                .createdAt(Instant.now())
                .build());
    }

    public List<NotificationDto> myNotifications(String userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(n -> NotificationDto.builder()
                        .id(n.getId())
                        .title(n.getTitle())
                        .message(n.getMessage())
                        .type(n.getType())
                        .referenceType(n.getReferenceType())
                        .referenceId(n.getReferenceId())
                        .read(n.isRead())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }

    public void markRead(String id, String userId) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!userId.equals(n.getUserId())) {
            throw new ForbiddenException("Cannot update another user's notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Data
    @Builder
    public static class NotificationDto {
        private String id;
        private String title;
        private String message;
        private String type;
        private String referenceType;
        private String referenceId;
        private boolean read;
        private Instant createdAt;
    }
}

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<NotificationService.NotificationDto>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.myNotifications(CurrentUser.require().getId())));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable String id) {
        notificationService.markRead(id, CurrentUser.require().getId());
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read", null));
    }
}
