package org.example.lmsservice.report.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.report.dto.CohortReportItem;
import org.example.lmsservice.report.repository.CohortReportDao;
import org.example.lmsservice.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports/cohorts")
@RequiredArgsConstructor
public class CohortReportController {
    private final CohortReportDao cohortReportDao;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    List<CohortReportItem> report(@RequestParam(defaultValue = "5") int minEnrollments) {
        if (minEnrollments < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MIN_ENROLLMENTS",
                    "Minimum enrollments cannot be negative");
        }
        return cohortReportDao.findByMinimumEnrollments(minEnrollments);
    }
}