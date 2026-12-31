package org.example.lmsservice.enrollment.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.enrollment.dto.EnrollmentMeItem;
import org.example.lmsservice.enrollment.dto.EnrollmentResponse;
import org.example.lmsservice.enrollment.dto.LessonCompletionResponse;
import org.example.lmsservice.enrollment.service.EnrollmentService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    @PostMapping("/cohorts/{cohortId}/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    EnrollmentResponse enroll(@PathVariable Long cohortId, @AuthenticationPrincipal LmsUser student) {
        return enrollmentService.enroll(cohortId, student);
    }

    @DeleteMapping("/enrollments/{enrollmentId}")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable Long enrollmentId, @AuthenticationPrincipal LmsUser student) {
        enrollmentService.withdraw(enrollmentId, student);
    }

    @GetMapping("/enrollments/me")
    @PreAuthorize("hasRole('STUDENT')")
    List<EnrollmentMeItem> getMyEnrollments(@AuthenticationPrincipal LmsUser student) {
        return enrollmentService.getMyEnrollments(student);
    }

    @PostMapping("/enrollments/{enrollmentId}/lessons/{lessonId}/complete")
    @PreAuthorize("hasRole('STUDENT')")
    LessonCompletionResponse completeLesson(@PathVariable Long enrollmentId, @PathVariable Long lessonId,
                                            @AuthenticationPrincipal LmsUser student) {
        return enrollmentService.completeLesson(enrollmentId, lessonId, student);
    }
}