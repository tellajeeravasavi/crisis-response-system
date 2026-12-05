package com.project.crisisresponse.hospital;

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
@RequestMapping("/api/hospitals")
@Tag(name = "Hospitals")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class HospitalController {

    private static final Set<String> SORTABLE = Set.of("name", "specialization", "totalBeds", "availableBeds",
            "availableIcuBeds", "status", "createdAt");

    private final HospitalService service;

    public HospitalController(HospitalService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<HospitalDtos.Response> list(
            @RequestParam(required = false) FacilityStatus status,
            @RequestParam(required = false) HospitalSpecialization specialization,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return service.list(status, specialization, search, pageable);
    }

    @GetMapping("/{id}")
    public HospitalDtos.Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public HospitalDtos.Response create(@Valid @RequestBody HospitalDtos.Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public HospitalDtos.Response update(@PathVariable UUID id, @Valid @RequestBody HospitalDtos.Request request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/capacity")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Update free beds / ICU beds / operating status")
    public HospitalDtos.Response updateCapacity(@PathVariable UUID id,
                                                @Valid @RequestBody HospitalDtos.CapacityRequest request) {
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
    @Operation(summary = "Ranked hospitals for a zone (capacity, ICU, distance, accessibility, specialization)")
    public List<HospitalDtos.Recommendation> recommend(@Valid @RequestBody HospitalDtos.RecommendRequest request) {
        return service.recommend(request.zoneId(), request.limit());
    }
}
