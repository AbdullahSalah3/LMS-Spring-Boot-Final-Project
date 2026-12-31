package org.example.lmsservice.enrollment.repository;

import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByStudentIdAndCohortId(Long studentId, Long cohortId);

    List<Enrollment> findByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);
}