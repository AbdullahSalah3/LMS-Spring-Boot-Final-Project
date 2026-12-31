package org.example.lmsservice.certificate.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.certificate.dto.LeaderboardItem;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.grading.service.GradeCalculator;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class CohortLeaderboardService {
    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final GradeCalculator gradeCalculator;

    @Transactional(readOnly = true)
    public List<LeaderboardItem> leaderboard(Long cohortId, LmsUser user) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Cohort not found"));
        boolean instructor = cohort.getCourse().getInstructor().getId().equals(user.getId());
        boolean student = enrollmentRepository.findByStudentIdAndCohortId(user.getId(), cohortId)
                .filter(enrollment -> enrollment.getStatus() != EnrollmentStatus.WITHDRAWN).isPresent();
        if (!instructor && !student && user.getRole() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "LEADERBOARD_FORBIDDEN", "You are not part of this cohort");
        }

        List<Assignment> assignments = assignmentRepository.findByCohortId(cohortId);
        List<LeaderboardItem> sorted = enrollmentRepository.findAllByCohortId(cohortId).stream()
                .filter(enrollment -> enrollment.getStatus() != EnrollmentStatus.WITHDRAWN)
                .map(enrollment -> new LeaderboardItem(enrollment.getStudent().getFullName(),
                        grade(enrollment, assignments, cohortId)))
                .sorted(Comparator.comparing(LeaderboardItem::grade, Comparator.reverseOrder())
                        .thenComparing(LeaderboardItem::studentName, String.CASE_INSENSITIVE_ORDER))
                .limit(10).toList();
        return IntStream.range(0, sorted.size())
                .mapToObj(index -> sorted.get(index).withRank(index + 1)).toList();
    }

    private BigDecimal grade(Enrollment enrollment, List<Assignment> assignments, Long cohortId) {
        if (enrollment.getFinalGrade() != null) {
            return enrollment.getFinalGrade();
        }
        List<Submission> submissions = submissionRepository.findByStudentIdAndAssignmentCohortId(
                enrollment.getStudent().getId(), cohortId);
        return gradeCalculator.calculate(assignments, submissions);
    }
}