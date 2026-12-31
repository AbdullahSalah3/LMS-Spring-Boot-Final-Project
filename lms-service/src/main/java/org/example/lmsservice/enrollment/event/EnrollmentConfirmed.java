package org.example.lmsservice.enrollment.event;

public record EnrollmentConfirmed(Long enrollmentId, Long studentId, Long cohortId) {
}