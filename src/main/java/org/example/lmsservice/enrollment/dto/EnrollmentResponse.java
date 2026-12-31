package org.example.lmsservice.enrollment.dto;

import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.enrollment.entity.Enrollment;

import java.time.Instant;

public record EnrollmentResponse(Long id, Long studentId, Long cohortId, EnrollmentStatus status, Instant enrolledAt) {
    public static EnrollmentResponse from(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getId(), enrollment.getStudent().getId(), enrollment.getCohort().getId(),
                enrollment.getStatus(), enrollment.getEnrolledAt());
    }
}