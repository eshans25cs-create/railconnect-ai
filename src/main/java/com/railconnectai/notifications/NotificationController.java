package com.railconnectai.notifications;

import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final InAppNotificationRepository notificationRepository;
    private final SecurityService securityService;

    public NotificationController(InAppNotificationRepository notificationRepository,
                                  SecurityService securityService) {
        this.notificationRepository = notificationRepository;
        this.securityService = securityService;
    }

    public record NotificationDto(
            Long id,
            String title,
            String message,
            String category,
            boolean read,
            Instant createdAt
    ) {
        static NotificationDto from(InAppNotification n) {
            return new NotificationDto(n.getId(), n.getTitle(), n.getMessage(),
                    n.getCategory(), n.isRead(), n.getCreatedAt());
        }
    }

    @GetMapping
    public List<NotificationDto> myNotifications() {
        User user = securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(NotificationDto::from)
                .toList();
    }

    @PostMapping("/{notificationId}/read")
    public NotificationDto markRead(@PathVariable Long notificationId) {
        User user = securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
        InAppNotification notif = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
        if (!notif.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Unauthorized notification access.");
        }
        notif.setRead(true);
        return NotificationDto.from(notificationRepository.save(notif));
    }
}
