package org.example.lmsservice.enrollment.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.dto.EnrollmentCohortItem;
import org.example.lmsservice.enrollment.dto.EnrollmentMeItem;
import org.example.lmsservice.enrollment.dto.EnrollmentPageResponse;
import org.example.lmsservice.enrollment.dto.EnrollmentResponse;
import org.example.lmsservice.enrollment.dto.LessonCompletionResponse;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.entity.LessonProgress;
import org.example.lmsservice.enrollment.event.EnrollmentConfirmed;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.enrollment.repository.LessonProgressRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EnrollmentService {
    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public EnrollmentResponse enroll(Long cohortId, LmsUser student) {
        Cohort cohort = cohortRepository.findByIdForUpdate(cohortId)
                .orElseThrow(() -> notFound("Cohort not found"));
        if (cohort.getStatus() != CohortStatus.OPEN) {
            throw conflict("COHORT_NOT_OPEN", "Cohort is not open for enrollment");
        }

        var existing = enrollmentRepository.findByStudentIdAndCohortId(student.getId(), cohortId);
        if (existing.isPresent() && existing.get().getStatus() != EnrollmentStatus.WITHDRAWN) {
            throw conflict("ALREADY_ENROLLED", "Student already has an enrollment in this cohort");
        }

        Course course = cohort.getCourse();
        if (course.getPrerequisite() != null && !enrollmentRepository.existsForStudentAndCourseWithStatus(
                student.getId(), course.getPrerequisite().getId(), EnrollmentStatus.PASSED)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PREREQUISITE_NOT_MET",
                    "The prerequisite course must be passed before enrollment");
        }
        if (enrollmentRepository.countByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE) >= cohort.getCapacity()) {
            throw conflict("COHORT_FULL", "Cohort has reached its enrollment capacity");
        }

        Enrollment enrollment = existing.orElseGet(Enrollment::new);
        enrollment.setStudent(student);
        enrollment.setCohort(cohort);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setFinalGrade(null);
        enrollment = enrollmentRepository.saveAndFlush(enrollment);
        eventPublisher.publishEvent(new EnrollmentConfirmed(enrollment.getId(), student.getId(), cohortId));
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void withdraw(Long enrollmentId, LmsUser student) {
        Enrollment enrollment = enrollmentRepository.findByIdForUpdate(enrollmentId)
                .orElseThrow(() -> notFound("Enrollment not found"));
        requireOwner(enrollment, student);
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE
                || enrollment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw conflict("ENROLLMENT_CANNOT_BE_WITHDRAWN", "Enrollment cannot be withdrawn now");
        }
        enrollment.setStatus(EnrollmentStatus.WITHDRAWN);
        enrollmentRepository.save(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentMeItem> getMyEnrollments(LmsUser student) {
        return enrollmentRepository.findByStudentId(student.getId()).stream().map(enrollment -> {
            Long courseId = enrollment.getCohort().getCourse().getId();
            long total = lessonRepository.countByCourseId(courseId);
            long completed = lessonProgressRepository.countByEnrollmentId(enrollment.getId());
            return new EnrollmentMeItem(enrollment.getId(), enrollment.getCohort().getCourse().getTitle(),
                    enrollment.getCohort().getName(), enrollment.getStatus(), percentage(completed, total),
                    enrollment.getFinalGrade());
        }).toList();
    }

    @Transactional
    public LessonCompletionResponse completeLesson(Long enrollmentId, Long lessonId, LmsUser student) {
        Enrollment enrollment = enrollmentRepository.findByIdForUpdate(enrollmentId)
                .orElseThrow(() -> notFound("Enrollment not found"));
        requireOwner(enrollment, student);
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw conflict("ENROLLMENT_NOT_ACTIVE", "Only active enrollments can complete lessons");
        }
        Cohort cohort = enrollment.getCohort();
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw conflict("COHORT_NOT_IN_PROGRESS", "Lessons can only be completed while the cohort is in progress");
        }
        Lesson lesson = lessonRepository.findById(lessonId).orElseThrow(() -> notFound("Lesson not found"));
        if (!lesson.getCourse().getId().equals(cohort.getCourse().getId())) {
            throw notFound("Lesson not found in this cohort's course");
        }
        if (lessonProgressRepository.findByEnrollmentIdAndLessonId(enrollmentId, lessonId).isEmpty()) {
            LessonProgress progress = new LessonProgress();
            progress.setEnrollment(enrollment);
            progress.setLesson(lesson);
            progress.setCompletedAt(Instant.now());
            lessonProgressRepository.save(progress);
        }
        long total = lessonRepository.countByCourseId(cohort.getCourse().getId());
        long completed = lessonProgressRepository.countByEnrollmentId(enrollmentId);
        return new LessonCompletionResponse(enrollmentId, lessonId, true, percentage(completed, total));
    }

    @Transactional(readOnly = true)
    public EnrollmentPageResponse getCohortEnrollments(Long cohortId, int page, int size, LmsUser currentUser) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be non-negative and size must be between 1 and 50");
        }
        Cohort cohort = cohortRepository.findById(cohortId).orElseThrow(() -> notFound("Cohort not found"));
        if (currentUser.getRole() != UserRole.ADMIN
                && !cohort.getCourse().getInstructor().getId().equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COHORT_FORBIDDEN", "You cannot view enrollments for this cohort");
        }
        Page<Enrollment> result = enrollmentRepository.findByCohortId(cohortId, PageRequest.of(page, size));
        var items = result.getContent().stream().map(enrollment -> new EnrollmentCohortItem(enrollment.getId(),
                enrollment.getStudent().getId(), enrollment.getStudent().getFullName(), enrollment.getStudent().getEmail(),
                enrollment.getStatus(), enrollment.getEnrolledAt(), enrollment.getFinalGrade())).toList();
        return new EnrollmentPageResponse(items, page, size, result.getTotalElements(), result.getTotalPages());
    }

    private void requireOwner(Enrollment enrollment, LmsUser student) {
        if (!enrollment.getStudent().getId().equals(student.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ENROLLMENT_FORBIDDEN", "You do not own this enrollment");
        }
    }

    private BigDecimal percentage(long completed, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(completed).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    private ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}