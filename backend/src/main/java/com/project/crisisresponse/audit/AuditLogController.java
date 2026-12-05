package com.project.crisisresponse.audit;

import com.project.crisisresponse.audit.dto.AuditLogResponse;
import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit-logs")
@Tag(name = "Audit logs", description = "Admin-only history of important actions")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class AuditLogController {

    private static final Set<String> SORTABLE = Set.of("createdAt", "action", "entityType", "userEmail");

    private final AuditService auditService;

    public AuditLogController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_ONLY)
    @Operation(summary = "Search audit logs (newest first)")
    public PageResponse<AuditLogResponse> search(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return auditService.search(action, entityType, userId, from, to, pageable);
    }
}
