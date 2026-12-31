package org.example.lmsservice.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;

import java.util.Set;

public record CourseUpdateRequest(
        @NotBlank @Size(min = 3, max = 150) String title,
        @NotBlank String description,
        @NotNull CourseLevel level,
        Long prerequisiteId,
        @NotNull Set<@NotBlank @Size(max = 100) String> tags) {
}