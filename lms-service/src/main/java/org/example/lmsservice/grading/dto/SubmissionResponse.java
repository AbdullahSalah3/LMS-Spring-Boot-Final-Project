package org.example.lmsservice.grading.dto;

import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.grading.entity.Submission;

import java.math.BigDecimal;
import java.time.Instant;

public record SubmissionResponse(Long id, Long assignmentId, Long studentId, String content, Instant submittedAt,
                                 boolean late, BigDecimal score, BigDecimal finalScore, String feedback,
                                 String aiFeedbackDraft, SubmissionStatus status) {
    public static SubmissionResponse from(Submission submission) {
        return new SubmissionResponse(submission.getId(), submission.getAssignment().getId(),
                submission.getStudent().getId(), submission.getContent(), submission.getSubmittedAt(), submission.isLate(),
                submission.getScore(), submission.getFinalScore(), submission.getFeedback(),
                submission.getAiFeedbackDraft(), submission.getStatus());
    }
}