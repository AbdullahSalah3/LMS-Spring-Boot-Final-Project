package org.example.lmsservice.assistant.dto;

public record FeedbackDraftTask(Long submissionId, String assignmentDescription, Integer maxScore,
                                String submission) {
}