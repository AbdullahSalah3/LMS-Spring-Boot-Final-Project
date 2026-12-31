package org.example.lmsservice.common.entity;

public final class DomainEnums {
    private DomainEnums() {
    }

    public enum UserRole {
        STUDENT, INSTRUCTOR, ADMIN
    }

    public enum CourseLevel {
        BEGINNER, INTERMEDIATE, ADVANCED
    }

    public enum CourseStatus {
        DRAFT, PUBLISHED, ARCHIVED
    }

    public enum CohortStatus {
        OPEN, IN_PROGRESS, COMPLETED, CANCELLED
    }

    public enum EnrollmentStatus {
        ACTIVE, WITHDRAWN, PASSED, FAILED
    }

    public enum LatePolicy {
        REJECT_LATE, FIXED_PENALTY
    }

    public enum SubmissionStatus {
        SUBMITTED, GRADED
    }
}