package org.example.lmsservice.grading.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmissionCreateRequest(@NotBlank String content) {
}