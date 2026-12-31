package org.example.lmsservice.enrollment.repository;

import jakarta.persistence.LockModeType;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e where e.id = :id")
    Optional<Enrollment> findByIdForUpdate(@Param("id") Long id);

    Optional<Enrollment> findByStudentIdAndCohortId(Long studentId, Long cohortId);

    List<Enrollment> findByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @Query("select case when count(e) > 0 then true else false end from Enrollment e " +
            "where e.student.id = :studentId and e.cohort.course.id = :courseId and e.status = :status")
    boolean existsForStudentAndCourseWithStatus(@Param("studentId") Long studentId,
                                                @Param("courseId") Long courseId,
                                                @Param("status") EnrollmentStatus status);

    @EntityGraph(attributePaths = {"cohort", "cohort.course"})
    List<Enrollment> findByStudentId(Long studentId);

    @EntityGraph(attributePaths = {"student"})
    Page<Enrollment> findByCohortId(Long cohortId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "cohort", "cohort.course"})
    Optional<Enrollment> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"student", "cohort", "cohort.course", "cohort.course.instructor"})
    List<Enrollment> findAllByCohortId(Long cohortId);
}