package org.example.lmsservice.grading.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.grading.dto.AssignmentCreateRequest;
import org.example.lmsservice.grading.dto.AssignmentResponse;
import org.example.lmsservice.grading.dto.GradeSubmissionRequest;
import org.example.lmsservice.grading.dto.SubmissionCreateRequest;
import org.example.lmsservice.grading.dto.SubmissionResponse;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GradingService {
    private final CohortRepository cohortRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final LatePolicyFactory latePolicyFactory;

    @Transactional
    public AssignmentResponse createAssignment(Long cohortId, AssignmentCreateRequest request, LmsUser instructor) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> notFound("Cohort not found"));
        if (!cohort.getCourse().getInstructor().getId().equals(instructor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COURSE_FORBIDDEN", "Only the course instructor can create assignments");
        }
        latePolicyFactory.forPolicy(request.latePolicy()).validatePenaltyPercent(request.penaltyPercent());
        Assignment assignment = new Assignment();
        assignment.setCohort(cohort);
        assignment.setTitle(request.title().trim());
        assignment.setDescription(request.description().trim());
        assignment.setMaxScore(request.maxScore());
        assignment.setDueAt(request.dueAt());
        assignment.setLatePolicy(request.latePolicy());
        assignment.setPenaltyPercent(request.penaltyPercent());
        return AssignmentResponse.from(assignmentRepository.save(assignment));
    }

    @Transactional
    public SubmissionResponse submit(Long assignmentId, SubmissionCreateRequest request, LmsUser student) {
        Assignment assignment = assignmentRepository.findDetailedById(assignmentId)
                .orElseThrow(() -> notFound("Assignment not found"));
        if (enrollmentRepository.findByStudentIdAndCohortId(student.getId(), assignment.getCohort().getId())
                .filter(enrollment -> enrollment.getStatus() == EnrollmentStatus.ACTIVE).isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACTIVE_ENROLLMENT_REQUIRED",
                    "An active enrollment in the assignment cohort is required");
        }
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "SUBMISSION_EXISTS", "A submission already exists for this assignment");
        }
        Instant submittedAt = Instant.now();
        boolean late = submittedAt.isAfter(assignment.getDueAt());
        LatePolicyStrategy strategy = latePolicyFactory.forPolicy(assignment.getLatePolicy());
        if (strategy.rejects(submittedAt, assignment.getDueAt())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "DEADLINE_PASSED", "The assignment deadline has passed");
        }
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent(request.content().trim());
        submission.setSubmittedAt(submittedAt);
        submission.setLate(late);
        submission.setStatus(SubmissionStatus.SUBMITTED);
        return SubmissionResponse.from(submissionRepository.save(submission));
    }

    @Transactional
    public SubmissionResponse grade(Long submissionId, GradeSubmissionRequest request, LmsUser instructor) {
        Submission submission = submissionRepository.findDetailedById(submissionId)
                .orElseThrow(() -> notFound("Submission not found"));
        requireCourseInstructor(submission, instructor);
        BigDecimal score = request.score();
        if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(BigDecimal.valueOf(submission.getAssignment().getMaxScore())) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "SCORE_OUT_OF_RANGE",
                    "Score must be between zero and the assignment max score");
        }
        LatePolicyStrategy strategy = latePolicyFactory.forPolicy(submission.getAssignment().getLatePolicy());
        submission.setScore(score.setScale(2, RoundingMode.HALF_UP));
        submission.setFinalScore(strategy.calculateFinalScore(submission.getAssignment(), score, submission.isLate()));
        submission.setFeedback(request.feedback().trim());
        submission.setStatus(SubmissionStatus.GRADED);
        return SubmissionResponse.from(submissionRepository.save(submission));
    }

    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(Long submissionId, LmsUser currentUser) {
        Submission submission = submissionRepository.findDetailedById(submissionId)
                .orElseThrow(() -> notFound("Submission not found"));
        boolean author = submission.getStudent().getId().equals(currentUser.getId());
        boolean instructor = submission.getAssignment().getCohort().getCourse().getInstructor()
                .getId().equals(currentUser.getId());
        if (!author && !instructor && currentUser.getRole() != UserRole.ADMIN) {
            throw notFound("Submission not found");
        }
        return SubmissionResponse.from(submission);
    }

    private void requireCourseInstructor(Submission submission, LmsUser instructor) {
        if (!submission.getAssignment().getCohort().getCourse().getInstructor().getId().equals(instructor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COURSE_FORBIDDEN", "Only the course instructor can grade submissions");
        }
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }
}