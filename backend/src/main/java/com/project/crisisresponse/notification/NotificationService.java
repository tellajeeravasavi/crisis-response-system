package com.project.crisisresponse.notification;

import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.auth.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    public record NotificationDto(
            UUID id,
            String type,
            String message,
            boolean read,
            Instant createdAt
    ) {
    }

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void create(UUID userId, String type, String message) {
        repository.save(new Notification(userId, type, message));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotifications() {
        AppUserPrincipal user = SecurityUtils.currentUser().orElse(null);
        UUID userId = user != null ? user.getId() : null;
        return repository.findForUser(userId).stream()
                .map(n -> new NotificationDto(n.getId(), n.getType(), n.getMessage(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void markAsRead(UUID id) {
        repository.findById(id).ifPresent(n -> n.setRead(true));
    }

    @Transactional
    public void markAllAsRead() {
        AppUserPrincipal user = SecurityUtils.currentUser().orElse(null);
        UUID userId = user != null ? user.getId() : null;
        repository.markAllAsRead(userId);
    }
}
