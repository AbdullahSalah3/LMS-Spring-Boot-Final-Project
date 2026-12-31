package org.example.lmsservice.assistant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.assistant.dto.AssistantAnswer;
import org.example.lmsservice.assistant.dto.LessonAskRequest;
import org.example.lmsservice.assistant.service.LessonAssistantService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonAssistantController {
    private final LessonAssistantService lessonAssistantService;

    @PostMapping("/{lessonId}/ask")
    @PreAuthorize("hasRole('STUDENT')")
    AssistantAnswer ask(@PathVariable Long lessonId, @Valid @RequestBody LessonAskRequest request,
                        @AuthenticationPrincipal LmsUser student) {
        return lessonAssistantService.ask(lessonId, request.question(), student);
    }
}