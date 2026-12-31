package org.example.lmsservice.assistant.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.assistant.dto.FeedbackDraftResult;
import org.example.lmsservice.assistant.service.AssistantFeedbackService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assignments")
@RequiredArgsConstructor
public class AssistantFeedbackController {
    private final AssistantFeedbackService assistantFeedbackService;

    @PostMapping("/{assignmentId}/ai-feedback")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    FeedbackDraftResult draftFeedback(@PathVariable Long assignmentId, @AuthenticationPrincipal LmsUser instructor) {
        return assistantFeedbackService.draftFeedback(assignmentId, instructor);
    }
}