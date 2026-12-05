package com.project.crisisresponse.audit;

import com.project.crisisresponse.audit.dto.AuditLogResponse;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.common.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditService {

    private static final int MAX_DETAILS_LENGTH = 2000;

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    /** Records an action performed by the currently authenticated user. */
    @Transactional
    public void record(AuditAction action, String entityType, UUID entityId, String details) {
        Optional<AppUserPrincipal> user = SecurityUtils.currentUser();
        save(user.map(AppUserPrincipal::getId).orElse(null),
                user.map(AppUserPrincipal::getEmail).orElse(null),
                action, entityType, entityId, details);
    }

    /** Records an action when there is no authenticated user yet (register, login). */
    @Transactional
    public void recordFor(UUID userId, String email, AuditAction action, String entityType,
                          UUID entityId, String details) {
        save(userId, email, action, entityType, entityId, details);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(AuditAction action, String entityType, UUID userId,
                                                 Instant from, Instant to, Pageable pageable) {
        Specification<AuditLog> spec = (root, query, cb) -> cb.conjunction();
        if (action != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), action));
        }
        if (entityType != null && !entityType.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("entityType"), entityType.trim()));
        }
        if (userId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("userId"), userId));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), to));
        }
        Page<AuditLog> page = repository.findAll(spec, pageable);
        return PageResponse.from(page.map(AuditLogResponse::from));
    }

    private void save(UUID userId, String email, AuditAction action, String entityType,
                      UUID entityId, String details) {
        String safeDetails = details == null ? null
                : details.length() > MAX_DETAILS_LENGTH ? details.substring(0, MAX_DETAILS_LENGTH) : details;
        repository.save(new AuditLog(userId, email, action, entityType, entityId, clientIp(), safeDetails));
    }

    private String clientIp() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpServletRequest request = servletAttributes.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
