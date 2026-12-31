package org.example.lmsservice.grading.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.example.lmsservice.common.entity.DomainEnums.LatePolicy;

import java.time.Instant;

public record AssignmentCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank String description,
        @NotNull @Positive Integer maxScore,
        @NotNull Instant dueAt,
        @NotNull LatePolicy latePolicy,
        @Min(0) @Max(50) Integer penaltyPercent) {
}