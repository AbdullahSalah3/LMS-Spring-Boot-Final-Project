package org.example.lmsservice.grading.service;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.LatePolicy;
import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.grading.dto.GradeSubmissionRequest;
import org.example.lmsservice.grading.dto.SubmissionCreateRequest;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GradingServiceTest {
    @Mock
    private CohortRepository cohortRepository;
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private LatePolicyFactory latePolicyFactory;
    @InjectMocks
    private GradingService gradingService;

    @Test
    void rejectLatePolicyReturnsDeadlinePassedForLateSubmission() {
        LmsUser student = user(11L, UserRole.STUDENT);
        Assignment assignment = assignment(LatePolicy.REJECT_LATE, Instant.now().minusSeconds(10));
        when(assignmentRepository.findDetailedById(3L)).thenReturn(Optional.of(assignment));
        when(enrollmentRepository.findByStudentIdAndCohortId(11L, 7L)).thenReturn(Optional.of(activeEnrollment()));
        when(submissionRepository.existsByAssignmentIdAndStudentId(3L, 11L)).thenReturn(false);
        LatePolicyStrategy strategy = new RejectLateStrategy();
        when(latePolicyFactory.forPolicy(LatePolicy.REJECT_LATE)).thenReturn(strategy);

        ApiException exception = assertThrows(ApiException.class,
                () -> gradingService.submit(3L, new SubmissionCreateRequest("work"), student));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
        assertEquals("DEADLINE_PASSED", exception.getCode());
        verify(submissionRepository, never()).save(any(Submission.class));
    }

    @Test
    void fixedPenaltyPolicyAcceptsLateSubmission() {
        LmsUser student = user(11L, UserRole.STUDENT);
        Assignment assignment = assignment(LatePolicy.FIXED_PENALTY, Instant.now().minusSeconds(10));
        assignment.setPenaltyPercent(20);
        when(assignmentRepository.findDetailedById(3L)).thenReturn(Optional.of(assignment));
        when(enrollmentRepository.findByStudentIdAndCohortId(11L, 7L)).thenReturn(Optional.of(activeEnrollment()));
        when(submissionRepository.existsByAssignmentIdAndStudentId(3L, 11L)).thenReturn(false);
        when(latePolicyFactory.forPolicy(LatePolicy.FIXED_PENALTY)).thenReturn(new FixedPenaltyStrategy());
        when(submissionRepository.save(any(Submission.class))).thenAnswer(invocation -> {
            Submission submission = invocation.getArgument(0);
            submission.setId(5L);
            return submission;
        });

        var response = gradingService.submit(3L, new SubmissionCreateRequest("work"), student);

        assertEquals(true, response.late());
        assertEquals(SubmissionStatus.SUBMITTED, response.status());
    }

    @Test
    void gradingAppliesFixedLatePenalty() {
        LmsUser instructor = user(20L, UserRole.INSTRUCTOR);
        Assignment assignment = assignment(LatePolicy.FIXED_PENALTY, Instant.now());
        assignment.setId(3L);
        assignment.setMaxScore(100);
        assignment.setPenaltyPercent(25);
        Submission submission = new Submission();
        submission.setId(5L);
        submission.setAssignment(assignment);
        submission.setStudent(user(11L, UserRole.STUDENT));
        submission.setLate(true);
        submission.setStatus(SubmissionStatus.SUBMITTED);
        when(submissionRepository.findDetailedById(5L)).thenReturn(Optional.of(submission));
        when(latePolicyFactory.forPolicy(LatePolicy.FIXED_PENALTY)).thenReturn(new FixedPenaltyStrategy());
        when(submissionRepository.save(submission)).thenReturn(submission);

        var response = gradingService.grade(5L, new GradeSubmissionRequest(new BigDecimal("80"), "Good work"), instructor);

        assertEquals(new BigDecimal("80.00"), response.score());
        assertEquals(new BigDecimal("60.00"), response.finalScore());
        assertEquals(SubmissionStatus.GRADED, response.status());
    }

    @Test
    void submissionAccessIsHiddenFromUnrelatedStudents() {
        Assignment assignment = assignment(LatePolicy.REJECT_LATE, Instant.now());
        assignment.setId(3L);
        LmsUser author = user(11L, UserRole.STUDENT);
        Submission submission = new Submission();
        submission.setId(5L);
        submission.setAssignment(assignment);
        submission.setStudent(author);
        when(submissionRepository.findDetailedById(5L)).thenReturn(Optional.of(submission));

        ApiException exception = assertThrows(ApiException.class,
                () -> gradingService.getSubmission(5L, user(12L, UserRole.STUDENT)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    private Assignment assignment(LatePolicy policy, Instant dueAt) {
        Assignment assignment = new Assignment();
        assignment.setId(3L);
        assignment.setCohort(cohort());
        assignment.setTitle("Assignment");
        assignment.setDescription("Description");
        assignment.setMaxScore(100);
        assignment.setDueAt(dueAt);
        assignment.setLatePolicy(policy);
        return assignment;
    }

    private Cohort cohort() {
        Course course = new Course();
        course.setId(4L);
        course.setTitle("Course");
        course.setDescription("Description");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(user(20L, UserRole.INSTRUCTOR));
        Cohort cohort = new Cohort();
        cohort.setId(7L);
        cohort.setCourse(course);
        cohort.setName("Cohort");
        cohort.setStatus(CohortStatus.IN_PROGRESS);
        cohort.setCapacity(10);
        return cohort;
    }

    private Enrollment activeEnrollment() {
        Enrollment enrollment = new Enrollment();
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return enrollment;
    }

    private LmsUser user(Long id, UserRole role) {
        LmsUser user = new LmsUser();
        user.setId(id);
        user.setFullName("User " + id);
        user.setEmail("user" + id + "@example.com");
        user.setRole(role);
        return user;
    }
}