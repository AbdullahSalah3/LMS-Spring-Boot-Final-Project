package org.example.lmsservice.enrollment.dto;

import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record EnrollmentCohortItem(Long id, Long studentId, String studentName, String studentEmail,
                                   EnrollmentStatus status, Instant enrolledAt, BigDecimal finalGrade) {
}