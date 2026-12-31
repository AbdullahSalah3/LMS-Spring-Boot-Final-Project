package org.example.lmsservice.grading.repository;

import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.grading.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    List<Submission> findByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    List<Submission> findByStudentIdAndAssignmentCohortId(Long studentId, Long cohortId);
}