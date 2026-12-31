package org.example.lmsservice.grading.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.grading.dto.AssignmentCreateRequest;
import org.example.lmsservice.grading.dto.AssignmentResponse;
import org.example.lmsservice.grading.dto.GradeSubmissionRequest;
import org.example.lmsservice.grading.dto.SubmissionCreateRequest;
import org.example.lmsservice.grading.dto.SubmissionResponse;
import org.example.lmsservice.grading.service.GradingService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class GradingController {
    private final GradingService gradingService;

    @PostMapping("/cohorts/{cohortId}/assignments")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    AssignmentResponse createAssignment(@PathVariable Long cohortId,
                                        @Valid @RequestBody AssignmentCreateRequest request,
                                        @AuthenticationPrincipal LmsUser instructor) {
        return gradingService.createAssignment(cohortId, request, instructor);
    }

    @PostMapping("/assignments/{assignmentId}/submissions")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    SubmissionResponse submit(@PathVariable Long assignmentId,
                              @Valid @RequestBody SubmissionCreateRequest request,
                              @AuthenticationPrincipal LmsUser student) {
        return gradingService.submit(assignmentId, request, student);
    }

    @PutMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    SubmissionResponse grade(@PathVariable Long submissionId,
                             @Valid @RequestBody GradeSubmissionRequest request,
                             @AuthenticationPrincipal LmsUser instructor) {
        return gradingService.grade(submissionId, request, instructor);
    }

    @GetMapping("/submissions/{submissionId}")
    SubmissionResponse getSubmission(@PathVariable Long submissionId,
                                     @AuthenticationPrincipal LmsUser user) {
        return gradingService.getSubmission(submissionId, user);
    }
}