package org.example.lmsservice.grading.repository;

import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.grading.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    List<Submission> findByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    List<Submission> findByStudentIdAndAssignmentCohortId(Long studentId, Long cohortId);

    @EntityGraph(attributePaths = {"student", "assignment", "assignment.cohort", "assignment.cohort.course",
            "assignment.cohort.course.instructor"})
    @Query("select s from Submission s where s.id = :id")
    Optional<Submission> findDetailedById(@Param("id") Long id);
}