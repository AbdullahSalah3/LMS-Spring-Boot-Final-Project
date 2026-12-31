package org.example.lmsservice.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;

public record CohortStatusRequest(@NotNull CohortStatus status) {
}