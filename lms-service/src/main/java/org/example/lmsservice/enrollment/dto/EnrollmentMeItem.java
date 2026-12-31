package org.example.lmsservice.enrollment.dto;

import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;

import java.math.BigDecimal;

public record EnrollmentMeItem(Long id, String courseTitle, String cohortName, EnrollmentStatus status,
                               BigDecimal progressPercent, BigDecimal finalGrade) {
}