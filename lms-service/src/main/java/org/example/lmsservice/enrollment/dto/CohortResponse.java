package org.example.lmsservice.enrollment.dto;

import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.enrollment.entity.Cohort;

import java.time.LocalDate;

public record CohortResponse(Long id, Long courseId, String name, LocalDate startDate, LocalDate endDate,
                             Integer capacity, CohortStatus status) {
    public static CohortResponse from(Cohort cohort) {
        return new CohortResponse(cohort.getId(), cohort.getCourse().getId(), cohort.getName(), cohort.getStartDate(),
                cohort.getEndDate(), cohort.getCapacity(), cohort.getStatus());
    }
}