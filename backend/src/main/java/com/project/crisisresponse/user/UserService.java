package com.project.crisisresponse.user;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.user.dto.UserResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return UserResponse.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserResponse::from));
    }

    @Transactional
    public UserResponse updateRoles(UUID id, Set<Role> roles) {
        User user = findOrThrow(id);
        UUID currentUserId = SecurityUtils.requireCurrentUser().getId();
        if (user.getId().equals(currentUserId) && !roles.contains(Role.ADMIN)) {
            throw new BusinessRuleException("You cannot remove your own ADMIN role");
        }
        Set<Role> before = Set.copyOf(user.getRoles());
        user.replaceRoles(roles);
        auditService.record(AuditAction.USER_ROLES_CHANGED, "User", user.getId(),
                "roles " + before + " -> " + roles);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse setEnabled(UUID id, boolean enabled) {
        User user = findOrThrow(id);
        if (user.getId().equals(SecurityUtils.requireCurrentUser().getId()) && !enabled) {
            throw new BusinessRuleException("You cannot disable your own account");
        }
        user.setEnabled(enabled);
        auditService.record(AuditAction.USER_ENABLED_CHANGED, "User", user.getId(), "enabled=" + enabled);
        return UserResponse.from(user);
    }

    private User findOrThrow(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
