package org.example.lmsservice.enrollment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.enrollment.dto.CohortCreateRequest;
import org.example.lmsservice.enrollment.dto.CohortResponse;
import org.example.lmsservice.enrollment.dto.CohortStatusRequest;
import org.example.lmsservice.enrollment.dto.EnrollmentPageResponse;
import org.example.lmsservice.enrollment.service.CohortService;
import org.example.lmsservice.enrollment.service.EnrollmentService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/cohorts")
@RequiredArgsConstructor
public class AdminCohortController {
    private final CohortService cohortService;
    private final EnrollmentService enrollmentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    CohortResponse create(@Valid @RequestBody CohortCreateRequest request) {
        return cohortService.create(request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    CohortResponse changeStatus(@PathVariable Long id, @Valid @RequestBody CohortStatusRequest request) {
        return cohortService.changeStatus(id, request.status());
    }

    @GetMapping("/{id}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    EnrollmentPageResponse listEnrollments(@PathVariable Long id,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @AuthenticationPrincipal LmsUser user) {
        return enrollmentService.getCohortEnrollments(id, page, size, user);
    }
}