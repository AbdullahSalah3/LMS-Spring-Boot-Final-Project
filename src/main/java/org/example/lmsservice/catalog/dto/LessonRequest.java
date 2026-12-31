package org.example.lmsservice.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record LessonRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank String content,
        @NotNull @Positive Integer orderIndex,
        @NotNull @Positive Integer durationMinutes) {
}