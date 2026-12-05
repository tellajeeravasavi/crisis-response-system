package com.project.crisisresponse.user;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
import com.project.crisisresponse.user.dto.UpdateEnabledRequest;
import com.project.crisisresponse.user.dto.UpdateRolesRequest;
import com.project.crisisresponse.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Admin-only user management")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
@PreAuthorize(Authorities.ADMIN_ONLY)
public class UserController {

    private static final Set<String> SORTABLE = Set.of("createdAt", "email", "fullName", "enabled");

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "List users")
    public PageResponse<UserResponse> list(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return userService.list(pageable);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable UUID id) {
        return userService.getById(id);
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Replace a user's roles")
    public UserResponse updateRoles(@PathVariable UUID id, @Valid @RequestBody UpdateRolesRequest request) {
        return userService.updateRoles(id, request.roles());
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "Enable or disable an account")
    public UserResponse setEnabled(@PathVariable UUID id, @Valid @RequestBody UpdateEnabledRequest request) {
        return userService.setEnabled(id, request.enabled());
    }
}
