package com.project.crisisresponse.notification;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Operational alerts and coordinator notifications")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get current user notifications and broadcast alerts")
    public List<NotificationService.NotificationDto> getNotifications() {
        return service.getMyNotifications();
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public void markAsRead(@PathVariable UUID id) {
        service.markAsRead(id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Mark all notifications as read")
    public void markAllAsRead() {
        service.markAllAsRead();
    }
}
