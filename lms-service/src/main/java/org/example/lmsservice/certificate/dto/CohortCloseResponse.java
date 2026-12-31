package org.example.lmsservice.certificate.dto;

import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;

import java.util.List;

public record CohortCloseResponse(Long cohortId, CohortStatus status, int passedCount, int failedCount,
                                  int certificatesIssued, List<String> verificationCodes) {
}