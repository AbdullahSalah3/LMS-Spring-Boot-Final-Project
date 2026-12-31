package org.example.lmsservice.enrollment.dto;

import java.util.List;

public record EnrollmentPageResponse(List<EnrollmentCohortItem> items, int page, int size,
                                     long totalItems, int totalPages) {
}