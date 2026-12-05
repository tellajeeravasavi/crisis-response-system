package com.project.crisisresponse.shelter;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/shelters")
@Tag(name = "Shelters")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class ShelterController {

    private static final Set<String> SORTABLE = Set.of("name", "totalCapacity", "availableCapacity",
            "status", "createdAt");

    private final ShelterService service;

    public ShelterController(ShelterService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ShelterDtos.Response> list(
            @RequestParam(required = false) FacilityStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return service.list(status, search, pageable);
    }

    @GetMapping("/{id}")
    public ShelterDtos.Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public ShelterDtos.Response create(@Valid @RequestBody ShelterDtos.Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public ShelterDtos.Response update(@PathVariable UUID id, @Valid @RequestBody ShelterDtos.Request request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/capacity")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Update free places / operating status")
    public ShelterDtos.Response updateCapacity(@PathVariable UUID id,
                                               @Valid @RequestBody ShelterDtos.CapacityRequest request) {
        return service.updateCapacity(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @PostMapping("/recommend")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Ranked shelters for a zone (distance, capacity, accessibility, facilities)")
    public List<ShelterDtos.Recommendation> recommend(@Valid @RequestBody ShelterDtos.RecommendRequest request) {
        return service.recommend(request.zoneId(), request.limit());
    }
}
