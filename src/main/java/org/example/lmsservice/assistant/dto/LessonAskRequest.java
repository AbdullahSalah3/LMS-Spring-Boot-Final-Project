package org.example.lmsservice.assistant.dto;

import jakarta.validation.constraints.NotBlank;

public record LessonAskRequest(@NotBlank String question) {
}