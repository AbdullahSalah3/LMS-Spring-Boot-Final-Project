package org.example.lmsservice.assistant.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.assistant.dto.FeedbackDraftTask;
import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssistantFeedbackPreparationService {
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    @Transactional(readOnly = true)
    public List<FeedbackDraftTask> prepare(Long assignmentId, LmsUser instructor) {
        Assignment assignment = assignmentRepository.findDetailedById(assignmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Assignment not found"));
        if (!assignment.getCohort().getCourse().getInstructor().getId().equals(instructor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COURSE_FORBIDDEN",
                    "Only the course instructor can request feedback drafts");
        }
        return submissionRepository.findByAssignmentIdAndStatus(assignmentId, SubmissionStatus.SUBMITTED).stream()
                .map(submission -> new FeedbackDraftTask(submission.getId(), assignment.getDescription(),
                        assignment.getMaxScore(), submission.getContent())).toList();
    }
}