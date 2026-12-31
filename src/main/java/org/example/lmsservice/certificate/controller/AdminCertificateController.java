package org.example.lmsservice.certificate.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.certificate.dto.CohortCloseResponse;
import org.example.lmsservice.certificate.service.CertificateService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/cohorts")
@RequiredArgsConstructor
public class AdminCertificateController {
    private final CertificateService certificateService;

    @PostMapping("/{cohortId}/close")
    @PreAuthorize("hasRole('ADMIN')")
    CohortCloseResponse close(@PathVariable Long cohortId) {
        return certificateService.closeCohort(cohortId);
    }
}