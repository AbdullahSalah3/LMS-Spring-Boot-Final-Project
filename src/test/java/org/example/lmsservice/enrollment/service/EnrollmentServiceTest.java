package org.example.lmsservice.enrollment.service;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.event.EnrollmentConfirmed;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.enrollment.repository.LessonProgressRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {
    @Mock
    private CohortRepository cohortRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private LessonProgressRepository lessonProgressRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void rejectsClosedCohortBeforeCheckingOtherRules() {
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.IN_PROGRESS, 10, null)));

        ApiException exception = assertThrows(ApiException.class, () -> enrollmentService.enroll(4L, student()));

        assertEquals("COHORT_NOT_OPEN", exception.getCode());
        verify(enrollmentRepository, never()).findByStudentIdAndCohortId(any(), any());
    }

    @Test
    void rejectsExistingEnrollmentBeforeCheckingPrerequisite() {
        LmsUser student = student();
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.OPEN, 10, course(9L))));
        Enrollment existing = new Enrollment();
        existing.setStatus(EnrollmentStatus.ACTIVE);
        when(enrollmentRepository.findByStudentIdAndCohortId(student.getId(), 4L)).thenReturn(Optional.of(existing));

        ApiException exception = assertThrows(ApiException.class, () -> enrollmentService.enroll(4L, student));

        assertEquals("ALREADY_ENROLLED", exception.getCode());
        verify(enrollmentRepository, never()).existsForStudentAndCourseWithStatus(any(), any(), any());
    }

    @Test
    void rejectsMissingPrerequisiteBeforeCheckingCapacity() {
        LmsUser student = student();
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.OPEN, 1, course(9L))));
        when(enrollmentRepository.findByStudentIdAndCohortId(student.getId(), 4L)).thenReturn(Optional.empty());
        when(enrollmentRepository.existsForStudentAndCourseWithStatus(student.getId(), 9L, EnrollmentStatus.PASSED))
                .thenReturn(false);

        ApiException exception = assertThrows(ApiException.class, () -> enrollmentService.enroll(4L, student));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
        assertEquals("PREREQUISITE_NOT_MET", exception.getCode());
        verify(enrollmentRepository, never()).countByCohortIdAndStatus(any(), any());
    }

    @Test
    void rejectsFullCohortAfterPrerequisiteChecks() {
        LmsUser student = student();
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.OPEN, 1, null)));
        when(enrollmentRepository.findByStudentIdAndCohortId(student.getId(), 4L)).thenReturn(Optional.empty());
        when(enrollmentRepository.countByCohortIdAndStatus(4L, EnrollmentStatus.ACTIVE)).thenReturn(1L);

        ApiException exception = assertThrows(ApiException.class, () -> enrollmentService.enroll(4L, student));

        assertEquals("COHORT_FULL", exception.getCode());
    }

    @Test
    void createsEnrollmentAndPublishesConfirmationWhenChecksPass() {
        LmsUser student = student();
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.OPEN, 2, null)));
        when(enrollmentRepository.findByStudentIdAndCohortId(student.getId(), 4L)).thenReturn(Optional.empty());
        when(enrollmentRepository.countByCohortIdAndStatus(4L, EnrollmentStatus.ACTIVE)).thenReturn(1L);
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment enrollment = invocation.getArgument(0);
            enrollment.setId(77L);
            return enrollment;
        });

        var response = enrollmentService.enroll(4L, student);

        assertEquals(EnrollmentStatus.ACTIVE, response.status());
        assertEquals(77L, response.id());
        verify(eventPublisher).publishEvent(new EnrollmentConfirmed(77L, student.getId(), 4L));
    }

    @Test
    void reactivatesWithdrawnEnrollmentAfterOtherChecksPass() {
        LmsUser student = student();
        when(cohortRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cohort(CohortStatus.OPEN, 2, null)));
        Enrollment withdrawn = new Enrollment();
        withdrawn.setStatus(EnrollmentStatus.WITHDRAWN);
        when(enrollmentRepository.findByStudentIdAndCohortId(student.getId(), 4L)).thenReturn(Optional.of(withdrawn));
        when(enrollmentRepository.countByCohortIdAndStatus(4L, EnrollmentStatus.ACTIVE)).thenReturn(1L);
        when(enrollmentRepository.saveAndFlush(withdrawn)).thenAnswer(invocation -> {
            Enrollment enrollment = invocation.getArgument(0);
            enrollment.setId(78L);
            return enrollment;
        });

        var response = enrollmentService.enroll(4L, student);

        assertEquals(EnrollmentStatus.ACTIVE, response.status());
        assertEquals(78L, response.id());
    }

    private LmsUser student() {
        LmsUser student = new LmsUser();
        student.setId(30L);
        student.setFullName("Student Name");
        student.setEmail("student@example.com");
        student.setRole(UserRole.STUDENT);
        return student;
    }

    private Course course(Long id) {
        Course course = new Course();
        course.setId(id);
        course.setTitle("Prerequisite " + id);
        course.setDescription("Course description");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        return course;
    }

    private Cohort cohort(CohortStatus status, int capacity, Course prerequisite) {
        Course course = course(3L);
        course.setPrerequisite(prerequisite);
        Cohort cohort = new Cohort();
        cohort.setId(4L);
        cohort.setCourse(course);
        cohort.setName("Cohort");
        cohort.setCapacity(capacity);
        cohort.setStatus(status);
        return cohort;
    }
}