package org.example.lmsservice.certificate.service;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CertificateServiceTest {
    @Mock
    private CohortRepository cohortRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private org.example.lmsservice.certificate.repository.CertificateRepository certificateRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Spy
    private GradeCalculator gradeCalculator = new GradeCalculator();
    @InjectMocks
    private CertificateService certificateService;

    @Test
    void refusesToCloseCohortWithoutAssignments() {
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort()));
        when(assignmentRepository.findByCohortId(4L)).thenReturn(List.of());

        ApiException exception = assertThrows(ApiException.class, () -> certificateService.closeCohort(4L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("NO_ASSIGNMENTS", exception.getCode());
    }

    @Test
    void closesCohortAndIssuesCertificateOnlyForPassingEnrollment() {
        Cohort cohort = cohort();
        Enrollment passing = enrollment(10L, "Passed Student");
        Enrollment failing = enrollment(11L, "Failed Student");
        Assignment assignment = new Assignment();
        assignment.setId(5L);
        assignment.setCohort(cohort);
        assignment.setMaxScore(100);
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort));
        when(assignmentRepository.findByCohortId(4L)).thenReturn(List.of(assignment));
        when(enrollmentRepository.findByCohortIdAndStatus(4L, EnrollmentStatus.ACTIVE))
                .thenReturn(List.of(passing, failing));
        Submission passingSubmission = new Submission();
        passingSubmission.setAssignment(assignment);
        passingSubmission.setStatus(SubmissionStatus.GRADED);
        passingSubmission.setFinalScore(new BigDecimal("60.00"));
        when(submissionRepository.findByStudentIdAndAssignmentCohortId(10L, 4L)).thenReturn(List.of(passingSubmission));
        when(submissionRepository.findByStudentIdAndAssignmentCohortId(11L, 4L)).thenReturn(List.of());
        when(certificateRepository.existsByVerificationCode(any())).thenReturn(false);
        when(certificateRepository.save(any())).thenAnswer(invocation -> {
            var certificate = invocation.getArgument(0, org.example.lmsservice.certificate.entity.Certificate.class);
            certificate.setId(91L);
            return certificate;
        });

        var result = certificateService.closeCohort(4L);

        assertEquals(CohortStatus.COMPLETED, result.status());
        assertEquals(1, result.passedCount());
        assertEquals(1, result.failedCount());
        assertEquals(1, result.certificatesIssued());
        assertEquals(EnrollmentStatus.PASSED, passing.getStatus());
        assertEquals(EnrollmentStatus.FAILED, failing.getStatus());
        verify(eventPublisher).publishEvent(any(org.example.lmsservice.certificate.event.CertificateIssued.class));
    }

    @Test
    void unknownCertificateCodeReturnsNotFound() {
        when(certificateRepository.findDetailsByVerificationCode("ABC123XY")).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () -> certificateService.verify("ABC123XY"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    private Cohort cohort() {
        Course course = new Course();
        course.setId(3L);
        course.setTitle("Course");
        course.setDescription("Course content");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        Cohort cohort = new Cohort();
        cohort.setId(4L);
        cohort.setCourse(course);
        cohort.setName("Cohort");
        cohort.setCapacity(20);
        cohort.setStatus(CohortStatus.IN_PROGRESS);
        return cohort;
    }

    private Enrollment enrollment(Long id, String name) {
        LmsUser user = new LmsUser();
        user.setId(id);
        user.setFullName(name);
        user.setEmail("student" + id + "@example.com");
        user.setRole(UserRole.STUDENT);
        Enrollment enrollment = new Enrollment();
        enrollment.setId(id);
        enrollment.setStudent(user);
        enrollment.setCohort(cohort());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return enrollment;
    }
}